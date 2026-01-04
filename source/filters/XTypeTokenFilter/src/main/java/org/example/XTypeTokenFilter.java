package org.example;

import org.apache.lucene.analysis.TokenFilter;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.analysis.tokenattributes.TypeAttribute;

import java.io.IOException;

public final class XTypeTokenFilter extends TokenFilter {

    public static final String TYPE_OK = "OK";
    public static final String TYPE_NOT_OK = "NOT_OK";

    private final CharTermAttribute termAttr = addAttribute(CharTermAttribute.class);
    private final TypeAttribute typeAttr = addAttribute(TypeAttribute.class);

    public XTypeTokenFilter(TokenStream input) {
        super(input);
    }

    @Override
    public boolean incrementToken() throws IOException {
        if (!input.incrementToken()) {
            return false;
        }

        if (termAttr.length() > 0) {
            char first = termAttr.buffer()[0];
            if (first == 'x' || first == 'X') {
                typeAttr.setType(TYPE_OK);
            } else {
                typeAttr.setType(TYPE_NOT_OK);
            }
        } else {
            typeAttr.setType(TYPE_NOT_OK);
        }

        return true;
    }
}
