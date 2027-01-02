#!/bin/bash
# RUSTC_WRAPPER for Linux builders with limited RAM. Only lower the main client crate.
if [[ "$2" == "--crate-name" && "$3" == "horizon_client" ]]; then
    exec "$@" -Zthreads=1 -Ccodegen-units=256 -Copt-level=0 -Zmir-opt-level=0 \
        -Zmir-strip-debuginfo=all-locals -Zfewer-names=yes -Zunstable-options --jobs-backend=1
fi
exec "$@"
