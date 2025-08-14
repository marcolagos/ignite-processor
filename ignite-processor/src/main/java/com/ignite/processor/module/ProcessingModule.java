package com.ignite.processor.module;

import com.company.fulcrum.proto.common.FileType;
import com.ignite.processor.config.ParsersConfig;
import com.ignite.processor.interfaces.FileParser;
import com.ignite.processor.interfaces.FileProvider;
import com.ignite.processor.interfaces.FileParserService;
import com.ignite.processor.interfaces.JobProcessingService;
import com.ignite.processor.parser.DocxFileParser;
import com.ignite.processor.parser.OcrFileParser;
import com.ignite.processor.parser.PdfFileParser;
import com.ignite.processor.parser.TxtFileParser;
import com.ignite.processor.parser.LlamaFileParser;
import com.ignite.processor.service.S3FileProvider;
import com.ignite.processor.service.FileParserServiceImpl;
import com.ignite.processor.service.JobProcessingServiceImpl;
import dagger.Binds;
import dagger.Module;
import dagger.Provides;

import javax.inject.Singleton;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@SuppressWarnings("unused")
@Module
public abstract class ProcessingModule {

    @Binds
    @Singleton
    abstract JobProcessingService bindJobProcessingService(JobProcessingServiceImpl impl);

    @Binds
    @Singleton
    abstract FileProvider bindDatabaseService(S3FileProvider impl);

    @Binds
    @Singleton
    abstract FileParserService bindFileParserService(FileParserServiceImpl impl);

    @Binds
    @Singleton
    abstract FileParser bindPdfParser(PdfFileParser impl);

    @Binds
    @Singleton
    abstract FileParser bindDocxParser(DocxFileParser impl);

    @Binds
    @Singleton
    abstract FileParser bindTxtParser(TxtFileParser impl);

    @Binds
    @Singleton
    abstract FileParser bindOcrParser(OcrFileParser impl);
    
    @Binds
    @Singleton
    abstract FileParser bindLlamaParser(LlamaFileParser impl);

    @Provides
    @Singleton
    static Map<FileType, FileParser> provideParserMap(
            ParsersConfig parsersConfig,
            PdfFileParser pdfFileParser,
            DocxFileParser docxFileParser,
            TxtFileParser txtFileParser,
            OcrFileParser ocrFileParser,
            LlamaFileParser llamaFileParser
    ) {
        return Stream.of(pdfFileParser, docxFileParser, txtFileParser, ocrFileParser, llamaFileParser)
                .filter(parser -> parsersConfig.isParserEnabled(parser.getClass().getSimpleName()))
                .collect(Collectors.toMap(
                        FileParser::getSupportedType,
                        parser -> parser
                ));
    }
}

