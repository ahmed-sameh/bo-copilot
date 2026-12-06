package com.bo.knowledge.ingestion;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** STAGE 1: PDF gives one section per page, Markdown one section per heading, other types are refused. */
class TextExtractorTest {

    private final TextExtractor extractor = new TextExtractor();

    @Test
    void markdownIsSplitByHeading() throws IOException {
        String md = "Intro line\n# Card fees\nReplacement costs EGP 150.\n## PIN reset\nFree at any branch.\n";
        List<ExtractedSection> sections = extractor.extract("fees.md", md.getBytes(StandardCharsets.UTF_8));

        assertThat(sections).extracting(ExtractedSection::section).containsExactly("Introduction", "Card fees", "PIN reset");
        assertThat(sections.get(1).text()).contains("EGP 150");
        assertThat(sections).allMatch(s -> s.pageNumber() == null);
    }

    @Test
    void pdfGivesOneSectionPerPage() throws IOException {
        List<ExtractedSection> pages = extractor.extract("guide.PDF", twoPagePdf());

        assertThat(pages).hasSize(2);
        assertThat(pages.get(0).section()).isEqualTo("Page 1");
        assertThat(pages.get(0).text()).contains("First page text");
        assertThat(pages.get(1).pageNumber()).isEqualTo(2);
        assertThat(pages.get(1).text()).contains("Second page text");
    }

    @Test
    void unsupportedTypeIsRejected() {
        assertThatThrownBy(() -> extractor.extract("photo.png", new byte[]{1, 2, 3}))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(".pdf");
    }

    @Test
    void corruptPdfFails() {
        assertThatThrownBy(() -> extractor.extract("broken.pdf", "not really a pdf".getBytes()))
                .isInstanceOf(IOException.class);
    }

    private static byte[] twoPagePdf() throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            for (String text : List.of("First page text", "Second page text")) {
                PDPage page = new PDPage();
                doc.addPage(page);
                try (PDPageContentStream content = new PDPageContentStream(doc, page)) {
                    content.beginText();
                    content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                    content.newLineAtOffset(50, 700);
                    content.showText(text);
                    content.endText();
                }
            }
            doc.save(out);
            return out.toByteArray();
        }
    }
}
