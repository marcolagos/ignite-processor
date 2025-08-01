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

@SuppressWarnings("unused")
@Module
public abstract class ParserModule {

    @Binds
    @IntoMap
    @FileTypeKey(FileType.PDF)
    abstract FileParser bindPdfParser(PdfFileParser impl);

    @Binds
    @IntoMap
    @FileTypeKey(FileType.DOCX)
    abstract FileParser bindDocxParser(DocxFileParser impl);

    @Binds
    @IntoMap
    @FileTypeKey(FileType.TXT)
    abstract FileParser bindTxtParser(TxtFileParser impl);

    @Provides
    @Singleton
    static Map<FileType, FileParser> provideParserMap(
            AppConfig appConfig,
            Map<FileType, FileParser> allParsers
    ) {
        return allParsers.entrySet().stream()
            .filter(entry -> appConfig.getFeatures().isParserEnabled(
                    entry.getValue().getClass().getSimpleName()
            ))
            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }
}

