package org.example;

import org.apache.lucene.search.Query;
import org.apache.lucene.search.QueryVisitor;

import java.util.Objects;

/**
 * Placeholder: replace with your real SpanQuery / payload filter query.
 * For now, it just exists so we can see it inside the rewritten query.
 */
final class PayloadSpanStubQuery extends Query {
    private final String field;
    private final String term;

    PayloadSpanStubQuery(String field, String term) {
        this.field = field;
        this.term = term;
    }

    @Override
    public String toString(String f) {
        return "PayloadSpanStub(field=" + field + ",term=" + term + ")";
    }

    @Override
    public void visit(QueryVisitor visitor) {

    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PayloadSpanStubQuery)) return false;
        PayloadSpanStubQuery that = (PayloadSpanStubQuery) o;
        return Objects.equals(field, that.field) && Objects.equals(term, that.term);
    }

    @Override
    public int hashCode() {
        return Objects.hash(field, term);
    }
}
