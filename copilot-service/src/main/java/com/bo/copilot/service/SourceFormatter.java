package com.bo.copilot.service;

import com.bo.copilot.dto.SearchHit;

import java.util.List;

/** Builds the numbered SOURCES block that goes into the prompt. */
public final class SourceFormatter {

    private SourceFormatter() {
    }

    public static String format(List<SearchHit> hits) {
        StringBuilder sb = new StringBuilder("SOURCES:\n");
        for (int i = 0; i < hits.size(); i++) {
            SearchHit h = hits.get(i);
            String where = h.pageNumber() != null ? "page " + h.pageNumber() : "section: " + h.section();
            sb.append("<source id=\"").append(i + 1).append("\" document=\"").append(h.documentTitle())
              .append("\" location=\"").append(where).append("\">\n")
              // the model must not be able to close our tag from inside a document
              .append(h.content().replace("<source", "(source").replace("</source>", "(/source)"))
              .append("\n</source>\n");
        }
        return sb.toString();
    }
}
