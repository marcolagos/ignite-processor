package com.ignite.processor.module;


import com.company.fulcrum.proto.common.FileType;
import com.ignite.processor.parser.DocxFileParser;
import com.ignite.processor.interfaces.FileParser;
import com.ignite.processor.parser.PdfFileParser;
import com.ignite.processor.parser.TxtFileParser;
import com.ignite.processor.qualifier.FileTypeKey;
import dagger.Binds;
import dagger.Module;
import dagger.multibindings.IntoMap;

@Module
public abstract class FileParserModule {

    @Binds
    @IntoMap
    @FileTypeKey(FileType.PDF) // custom key annotation
    abstract FileParser bindPdfParser(PdfFileParser impl);

    @Binds
    @IntoMap
    @FileTypeKey(FileType.DOCX)
    abstract FileParser bindDocxParser(DocxFileParser impl);

    @Binds
    @IntoMap
    @FileTypeKey(FileType.TXT)
    abstract FileParser bindTxtParser(TxtFileParser impl);
}
