package org.example;

import org.apache.lucene.analysis.TokenStream;
import org.elasticsearch.index.IndexSettings;
import org.elasticsearch.index.analysis.AbstractTokenFilterFactory;
import org.elasticsearch.common.settings.Settings;
import org.elasticsearch.env.Environment;

public class XTypeTokenFilterFactory extends AbstractTokenFilterFactory {

    public XTypeTokenFilterFactory(
            IndexSettings indexSettings,
            Environment environment,
            String name,
            Settings settings
    ) {
        super(name, settings);
    }

    @Override
    public TokenStream create(TokenStream tokenStream) {
        return new XTypeTokenFilter(tokenStream);
    }
}
