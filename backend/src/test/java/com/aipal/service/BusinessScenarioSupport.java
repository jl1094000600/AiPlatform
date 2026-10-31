package com.aipal.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;

public final class BusinessScenarioSupport {
    private BusinessScenarioSupport() {}

    public static void metadata(Class<?>... entities) {
        for (Class<?> entity : entities) {
            TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(),
                    "business-scenarios-" + entity.getSimpleName()), entity);
        }
    }
}
