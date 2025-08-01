package com.ignite.processor.qualifier;

import com.company.fulcrum.proto.common.FileType;
import dagger.MapKey;

@SuppressWarnings("unused")
@MapKey
public @interface FileTypeKey {
    FileType value();
}