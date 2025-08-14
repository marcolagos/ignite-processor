package com.ignite.processor.parser.helper;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.ArrayList;
import java.util.List;

public class ManualDocxTextExtractor {

    /**
     * Extracts plain text from a DOCX file byte array, including main document,
     * all headers, and all footers.
     */
    public static String extractText(byte[] fileData) {
        if (fileData == null || fileData.length == 0) {
            return "";
        }

        List<String> docParts = new ArrayList<>();

        try (ByteArrayInputStream bais = new ByteArrayInputStream(fileData);
             ZipInputStream zis = new ZipInputStream(bais)) {

            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                String name = entry.getName().toLowerCase();

                if ("word/document.xml".equals(name) ||
                    name.startsWith("word/header") && name.endsWith(".xml") ||
                    name.startsWith("word/footer") && name.endsWith(".xml")) {

                    ByteArrayOutputStream xmlBytes = new ByteArrayOutputStream();
                    byte[] buffer = new byte[4096];
                    int len;
                    while ((len = zis.read(buffer)) != -1) {
                        xmlBytes.write(buffer, 0, len);
                    }
                    zis.closeEntry();

                    String xmlContent = xmlBytes.toString(StandardCharsets.UTF_8);
                    String text = extractTextFromXml(xmlContent);
                    docParts.add(text);
                } else {
                    zis.closeEntry();
                }
            }

        } catch (IOException e) {
            throw new RuntimeException("Error extracting text from DOCX", e);
        }

        // Join all parts with new lines separating document, headers, footers
        return String.join("\n\n", docParts).trim();
    }

    /**
     * Simple XML tag stripper for DOCX parts.
     * Converts <w:p> paragraphs to new lines, strips all other tags,
     * and decodes common XML entities.
     */
    private static String extractTextFromXml(String xmlContent) {
        if (xmlContent == null || xmlContent.isEmpty()) {
            return "";
        }

        return xmlContent
                // Replace paragraph tags with newlines
                .replaceAll("(?s)<w:p[^>]*>", "\n")
                .replaceAll("(?s)</w:p>", "\n")
                // Remove all remaining tags
                .replaceAll("(?s)<[^>]+>", "")
                // Decode common XML entities
                .replaceAll("&amp;", "&")
                .replaceAll("&lt;", "<")
                .replaceAll("&gt;", ">")
                .replaceAll("&quot;", "\"")
                .replaceAll("&#39;", "'")
                // Normalize multiple newlines
                .replaceAll("\\n+", "\n")
                .trim();
    }
}