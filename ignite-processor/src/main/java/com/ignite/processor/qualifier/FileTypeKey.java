package com.ignite.processor.qualifier;

import com.company.fulcrum.proto.common.FileType;
import dagger.MapKey;

@MapKey
public @interface FileTypeKey {
    FileType value();
}