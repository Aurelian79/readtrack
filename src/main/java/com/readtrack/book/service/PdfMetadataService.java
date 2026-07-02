package com.readtrack.book.service;

import com.readtrack.book.dto.PdfMetadata;
import com.readtrack.common.util.StringUtil;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;

@Service
public class PdfMetadataService {

    @Value("${app.pdf.max-pages:5000}")
    private int maxPages;

    public PdfMetadata extract(Path path) {
        try (PDDocument document = Loader.loadPDF(path.toFile())) {
            if (document.getNumberOfPages() > maxPages) {
                throw new IllegalArgumentException("PDF exceeds maximum allowed page count of " + maxPages);
            }

            PDDocumentInformation information = document.getDocumentInformation();
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setStartPage(1);
            stripper.setEndPage(Math.min(document.getNumberOfPages(), 3));

            String sample = normalize(stripper.getText(document));
            return new PdfMetadata(
                    StringUtil.blankToNull(information.getTitle()),
                    StringUtil.blankToNull(information.getAuthor()),
                    document.getNumberOfPages(),
                    sample.length() > 4000 ? sample.substring(0, 4000) : sample
            );
        } catch (IOException ex) {
            throw new IllegalArgumentException("Unable to read PDF metadata", ex);
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.replaceAll("\\s+", " ").trim();
    }
}
