#!/bin/bash

sleep 2

awslocal s3 mb s3://test-bucket
echo "✓ S3 bucket 'test-bucket' created successfully"

echo "Available S3 buckets:"
awslocal s3 ls