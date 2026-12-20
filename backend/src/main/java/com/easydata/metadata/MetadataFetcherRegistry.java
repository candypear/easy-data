package com.easydata.metadata;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * MetadataFetcher SPI 策略注册表
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
public class MetadataFetcherRegistry {

    private final List<MetadataFetcher> fetchers;

    public MetadataFetcherRegistry(List<MetadataFetcher> fetchers) {
        this.fetchers = fetchers;
    }

    /**
     * 按方言类型解析最高优先级的 MetadataFetcher 实现
     *
     * @param dbType 方言类型
     * @return 匹配的采集器
     */
    public MetadataFetcher resolve(String dbType) {
        for (MetadataFetcher fetcher : fetchers) {
            if (fetcher.supports(dbType)) {
                return fetcher;
            }
        }
        throw new IllegalStateException("未注册任何 MetadataFetcher 实现");
    }
}
