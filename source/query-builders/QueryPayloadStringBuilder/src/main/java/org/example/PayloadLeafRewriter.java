package org.example;

import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.tokenattributes.TypeAttribute;
import org.apache.lucene.search.*;
import org.apache.lucene.index.Term;
import org.elasticsearch.index.analysis.NamedAnalyzer;
import org.elasticsearch.index.query.SearchExecutionContext;
import org.elasticsearch.index.mapper.MappedFieldType;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

final class PayloadLeafRewriter {

    private PayloadLeafRewriter() {}

    static Query rewrite(Query query, SearchExecutionContext ctx) throws IOException {
        switch (query) {
            case null -> {
                return null;
            }
            case BooleanQuery bq -> {
                BooleanQuery.Builder b = new BooleanQuery.Builder();
                for (BooleanClause c : bq.clauses()) {
                    b.add(rewrite(c.getQuery(), ctx), c.getOccur());
                }
                return b.build();
            }
            case DisjunctionMaxQuery dmq -> {
                List<Query> disj = new ArrayList<>();
                for (Query sub : dmq.getDisjuncts()) {
                    disj.add(rewrite(sub, ctx));
                }
                return new DisjunctionMaxQuery(disj, dmq.getTieBreakerMultiplier());
            }
            case BoostQuery bq -> {
                return new BoostQuery(Objects.requireNonNull(rewrite(bq.getQuery(), ctx)), bq.getBoost());
            }
            case ConstantScoreQuery csq -> {
                return new ConstantScoreQuery(Objects.requireNonNull(rewrite(csq.getQuery(), ctx)));
            }
            case TermQuery tq -> {
                Term t = tq.getTerm();
                return maybeWrapTermQuery(tq, t, ctx);
            }
            default -> {
            }
        }

        // leave phrases, ranges, wildcard, etc. unchanged for first iteration
        return query;
    }

    private static Query maybeWrapTermQuery(Query original, Term term, SearchExecutionContext ctx) throws IOException {
        String field = term.field();
        String text = term.text();

        NamedAnalyzer analyzer = searchAnalyzerForField(ctx, field);
        if (analyzer == null) return original;

        String tokenType = analyzeFirstTokenType(analyzer, field, text);
        if (tokenType == null) return original;

        if (PartKind.isPayloadNeededType(tokenType)) {
            Query payloadSpan = new PayloadSpanStubQuery(field, text);

            BooleanQuery.Builder builder = new BooleanQuery.Builder();
            builder.add(original, BooleanClause.Occur.MUST);

            // To avoid scoring, filter clause is used
            builder.add(payloadSpan, BooleanClause.Occur.FILTER);

            return builder.build();
        }

        return original;
    }

    private static NamedAnalyzer searchAnalyzerForField(SearchExecutionContext ctx, String field) {
        MappedFieldType ft = ctx.getFieldType(field);
        if (ft != null && ft.getTextSearchInfo() != null && ft.getTextSearchInfo().searchAnalyzer() != null) {
            return ft.getTextSearchInfo().searchAnalyzer();
        }
        return ctx.getIndexAnalyzers().getDefaultSearchAnalyzer();
    }

    private static String analyzeFirstTokenType(NamedAnalyzer analyzer, String field, String text) throws IOException {
        try (TokenStream tokenStream = analyzer.tokenStream(field, text)) {
            TypeAttribute typeAttr = tokenStream.addAttribute(TypeAttribute.class);

            tokenStream.reset();
            if (!tokenStream.incrementToken()) {
                tokenStream.end();
                return null;
            }
            String type = typeAttr.type();
            tokenStream.end();
            return type;
        }
    }
}
