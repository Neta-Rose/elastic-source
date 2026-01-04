package org.example;

import org.apache.lucene.search.Query;
import org.elasticsearch.TransportVersion;
import org.elasticsearch.common.ParsingException;
import org.elasticsearch.common.io.stream.StreamInput;
import org.elasticsearch.common.io.stream.StreamOutput;
import org.elasticsearch.index.query.AbstractQueryBuilder;
import org.elasticsearch.index.query.Operator;
import org.elasticsearch.index.query.QueryStringQueryBuilder;
import org.elasticsearch.index.query.SearchExecutionContext;
import org.elasticsearch.xcontent.XContentBuilder;
import org.elasticsearch.xcontent.XContentParser;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class QueryPayloadStringBuilder extends AbstractQueryBuilder<QueryPayloadStringBuilder> {
    public static final String NAME = "query_payload_string";

    private static final String QUERY_FIELD = "query";
    private static final String FIELDS_FIELD = "fields";
    private static final String DEFAULT_OPERATOR_FIELD = "default_operator";

    private final String query;
    private final List<String> fields;
    private final Operator defaultOperator;

    public QueryPayloadStringBuilder(String query,
                                     List<String> fields,
                                     Operator defaultOperator) {
        this.query = Objects.requireNonNull(query, "query must not be null");
        this.fields = fields == null ? List.of() : List.copyOf(fields);
        this.defaultOperator = defaultOperator == null ? Operator.OR : defaultOperator;
    }

    public QueryPayloadStringBuilder(StreamInput in) throws IOException {
        super(in);
        this.query = in.readString();
        this.fields = in.readStringCollectionAsList();
        this.defaultOperator = Operator.readFromStream(in);
    }

    @Override
    protected void doWriteTo(StreamOutput out) throws IOException {
        out.writeString(query);
        out.writeStringCollection(fields);
        defaultOperator.writeTo(out);
    }

    @Override
    public String getWriteableName() {
        return NAME;
    }

    @Override
    public TransportVersion getMinimalSupportedVersion() {
        return TransportVersion.current();
    }

    @Override
    protected Query doToQuery(SearchExecutionContext context) throws IOException {
        // Delegate to query_string builder
        QueryStringQueryBuilder inner = new QueryStringQueryBuilder(query);
        inner.defaultOperator(defaultOperator);
        for (String f : fields) {
            inner.field(f);
        }

        Query base = inner.toQuery(context);

        // Rewrite leaves
        return PayloadLeafRewriter.rewrite(base, context);
    }

    /**
     * Serialize this builder back to XContent (used for explain / caching / transport, etc.)
     */
    @Override
    protected void doXContent(XContentBuilder builder, Params params) throws IOException {
        builder.startObject(NAME);
        builder.field(QUERY_FIELD, query);

        if (!fields.isEmpty()) {
            builder.field(FIELDS_FIELD, fields);
        }

        builder.field(DEFAULT_OPERATOR_FIELD, defaultOperator.toString());

//        printBoostAndQueryName(builder);
        boostAndQueryNameToXContent(builder);
        builder.endObject();
    }

    /**
     * Parse from XContent.
     * Supports:
     * { "query_payload_string": { "query": "...", "fields": ["a","b"], "default_operator":"AND", "type_to_wrap":"OK" } }
     */
    public static QueryPayloadStringBuilder fromXContent(XContentParser parser) throws IOException {
        String query = null;
        List<String> fields = new ArrayList<>();
        Operator op = Operator.OR;
        String typeToWrap = "OK";

        float boost = DEFAULT_BOOST;
        String queryName = null;

        // parser is positioned at START_OBJECT of the inner object
        XContentParser.Token token;
        String currentFieldName = null;

        while ((token = parser.nextToken()) != XContentParser.Token.END_OBJECT) {
            if (token == XContentParser.Token.FIELD_NAME) {
                currentFieldName = parser.currentName();
            } else if (token.isValue()) {
                if (QUERY_FIELD.equals(currentFieldName)) {
                    query = parser.text();
                } else if (DEFAULT_OPERATOR_FIELD.equals(currentFieldName)) {
                    String s = parser.text();
                    op = "AND".equalsIgnoreCase(s) ? Operator.AND : Operator.OR;
                } else if (BOOST_FIELD.equals(currentFieldName)) {
                    boost = parser.floatValue();
                } else if (NAME_FIELD.equals(currentFieldName)) {
                    queryName = parser.text();
                } else {
                    throw new ParsingException(parser.getTokenLocation(),
                            "Unknown field [" + currentFieldName + "] in [" + NAME + "]");
                }
            } else if (token == XContentParser.Token.START_ARRAY) {
                if (FIELDS_FIELD.equals(currentFieldName)) {
                    while (parser.nextToken() != XContentParser.Token.END_ARRAY) {
                        fields.add(parser.text());
                    }
                } else {
                    throw new ParsingException(parser.getTokenLocation(),
                            "Unknown array field [" + currentFieldName + "] in [" + NAME + "]");
                }
            } else {
                throw new ParsingException(parser.getTokenLocation(),
                        "Unsupported token [" + token + "] in [" + NAME + "]");
            }
        }

        if (query == null) {
            throw new ParsingException(parser.getTokenLocation(),
                    "Field [" + QUERY_FIELD + "] is required for [" + NAME + "]");
        }

        QueryPayloadStringBuilder qb = new QueryPayloadStringBuilder(query, fields, op);
        qb.boost(boost);
        if (queryName != null) qb.queryName(queryName);
        return qb;
    }

    @Override
    protected boolean doEquals(QueryPayloadStringBuilder other) {
        return Objects.equals(query, other.query)
                && Objects.equals(fields, other.fields)
                && defaultOperator == other.defaultOperator;
    }

    @Override
    protected int doHashCode() {
        return Objects.hash(query, fields, defaultOperator);
    }
}
