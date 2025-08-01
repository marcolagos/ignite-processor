package com.ignite.processor.interfaces;

import com.ignite.processor.common.Job;

public interface DatabaseService {
    byte[] download(Job job) throws InterruptedException;
}
