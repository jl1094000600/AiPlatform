package com.aipal.service;

import com.aipal.config.WebConfig;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.lang.reflect.Modifier;
import java.time.LocalDateTime;
import java.util.UUID;

/** Isolated H2 database with the production tenant interceptor and field filling. */
final class BusinessDatabase {
    final DriverManagerDataSource dataSource = new DriverManagerDataSource(
            "jdbc:h2:mem:business-"+UUID.randomUUID()+";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=5000", "sa", "");
    final JdbcTemplate jdbc = new JdbcTemplate(dataSource);
    private SqlSessionTemplate sql;

    BusinessDatabase(Class<?>[] entities, Class<?>... mappers) throws Exception {
        for (Class<?> entity : entities) {
            StringBuilder columns=new StringBuilder();
            for (var f:entity.getDeclaredFields()) {
                TableField field=f.getAnnotation(TableField.class);
                if (Modifier.isStatic(f.getModifiers()) || field!=null&&!field.exist()) continue;
                if (!columns.isEmpty()) columns.append(',');
                String name=field!=null&&!field.value().isBlank()?field.value():f.getName().replaceAll("([a-z0-9])([A-Z])","$1_$2").toLowerCase();
                String type=f.getType()==Long.class?"BIGINT":f.getType()==Integer.class?"INT":f.getType()==LocalDateTime.class?"TIMESTAMP":"VARCHAR(20000)";
                columns.append(name).append(' ').append(name.equals("id")?"BIGINT AUTO_INCREMENT PRIMARY KEY":type);
                if (name.equals("is_deleted")) columns.append(" DEFAULT 0");
            }
            jdbc.execute("CREATE TABLE "+entity.getAnnotation(TableName.class).value()+" ("+columns+")");
        }
        MybatisConfiguration config=new MybatisConfiguration(); config.setMapUnderscoreToCamelCase(true);
        for (Class<?> mapper:mappers) config.addMapper(mapper);
        var factory=new MybatisSqlSessionFactoryBean(); factory.setDataSource(dataSource); factory.setConfiguration(config);
        factory.setGlobalConfig(new GlobalConfig().setMetaObjectHandler(new WebConfig()));
        factory.setPlugins(new WebConfig().mybatisPlusInterceptor());
        sql=new SqlSessionTemplate(factory.getObject());
    }
    <T> T mapper(Class<T> type) { return sql.getMapper(type); }
}
