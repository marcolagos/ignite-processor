package com.ignite.processor.parser;

import com.company.denarro.proto.common.FileType;
import com.ignite.processor.interfaces.FileParser;
import com.ignite.processor.common.Constants;
import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;

@Singleton
public class OcrFileParser implements FileParser {

    private static final Logger logger = LoggerFactory.getLogger(OcrFileParser.class);

    private final ITesseract tesseract;

    @Inject
    public OcrFileParser() {
        tesseract = new Tesseract();
        tesseract.setDatapath(Constants.TESSERACT_DATA_PATH);
        tesseract.setLanguage(Constants.TESSERACT_LANGUAGE);
    }

    @Override
    public String parse(byte[] fileData) {
        try (InputStream inputStream = new ByteArrayInputStream(fileData)) {
            BufferedImage image = ImageIO.read(inputStream);
            if (image == null) {
                logger.warn("Input stream could not be decoded into an image");
                return "";
            }
            String result = tesseract.doOCR(image);
            logger.debug("OCR parsing successful, extracted {} characters", result.length());
            return result;
        } catch (IOException e) {
            logger.error("Failed to read image for OCR", e);
            throw new RuntimeException("Failed to read image for OCR", e);
        } catch (TesseractException e) {
            logger.error("OCR parsing failed", e);
            throw new RuntimeException("OCR parsing failed", e);
        }
    }

    @Override
    public FileType getSupportedType() {
        return FileType.IMAGE;
    }
}
