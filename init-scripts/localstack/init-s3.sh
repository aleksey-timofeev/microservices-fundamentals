#!/bin/bash
set -eu

IFS=',' read -ra BUCKETS <<< "$AWS_S3_BUCKETS"

for bucket in "${BUCKETS[@]}"; do
    if ! awslocal s3api head-bucket --bucket "$bucket" 2>/dev/null; then
        awslocal s3 mb "s3://${bucket}"
    fi
done