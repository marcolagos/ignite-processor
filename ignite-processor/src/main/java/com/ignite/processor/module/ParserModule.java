package com.ignite.processor.module;

import com.company.fulcrum.proto.common.FileType;
import com.ignite.processor.config.AppConfig;
import com.ignite.processor.parser.DocxFileParser;
import com.ignite.processor.interfaces.FileParser;
import com.ignite.processor.parser.PdfFileParser;
import com.ignite.processor.parser.TxtFileParser;
import com.ignite.processor.qualifier.FileTypeKey;
import dagger.Binds;
import dagger.Module;
import dagger.Provides;
import dagger.multibindings.IntoMap;

import javax.inject.Singleton;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@SuppressWarnings("unused")
@Module
public abstract class ParserModule {

    @Binds
    @Singleton
    abstract FileParser bindPdfParser(PdfFileParser impl);

    @Binds
    @Singleton
    abstract FileParser bindDocxParser(DocxFileParser impl);

    @Binds
    @Singleton
    abstract FileParser bindTxtParser(TxtFileParser impl);

    @Provides
    @Singleton
    static Map<FileType, FileParser> provideParserMap(
            AppConfig appConfig,
            PdfFileParser pdfFileParser,
            DocxFileParser docxFileParser,
            TxtFileParser txtFileParser
    ) {
        return Stream.of(pdfFileParser, docxFileParser, txtFileParser)
            .filter(parser -> appConfig.getFeatures()
                    .isParserEnabled(parser.getClass().getSimpleName()))
            .collect(Collectors.toMap(
                    FileParser::getSupportedType,
                    parser -> parser
            ));
    }
}

