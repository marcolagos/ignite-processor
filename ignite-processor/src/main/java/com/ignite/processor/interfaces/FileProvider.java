package com.ignite.processor.interfaces;

import com.ignite.processor.common.Job;

public interface FileProvider {
    byte[] download(Job job) throws InterruptedException;
}
