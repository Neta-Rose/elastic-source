package org.example;

import org.elasticsearch.index.analysis.TokenFilterFactory;
import org.elasticsearch.indices.analysis.AnalysisModule.AnalysisProvider;
import org.elasticsearch.plugins.ActionPlugin;
import org.elasticsearch.plugins.AnalysisPlugin;
import org.elasticsearch.plugins.Plugin;
import org.elasticsearch.plugins.SearchPlugin;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Main Elasticsearch plugin entrypoint for the Elastic Source plugin lab.
 * 
 * This plugin provides:
 * - Custom analysis components (token filters)
 * - Custom search components (query builders, etc.)
 */
public class ElasticSourcePlugin extends Plugin implements AnalysisPlugin, SearchPlugin, ActionPlugin {

    @Override
    public Map<String, AnalysisProvider<TokenFilterFactory>> getTokenFilters() {
        Map<String, AnalysisProvider<TokenFilterFactory>> filters = new HashMap<>();
        filters.put("xtype", XTypeTokenFilterFactory::new
        );
        return filters;
    }

    @Override
    public List<QuerySpec<?>> getQueries() {
        return List.of(new QuerySpec<>(
                QueryPayloadStringBuilder.NAME,
                QueryPayloadStringBuilder::new,
                QueryPayloadStringBuilder::fromXContent
        ));
    }
}

