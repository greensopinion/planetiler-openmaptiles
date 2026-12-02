#!/bin/bash

# Script to convert mbtiles to pmtiles and upload to GCP bucket
# Usage: ./convert-and-upload-pmtiles.sh

set -e  # Exit on error

# Configuration
INPUT_FILE="data/output.mbtiles"
OUTPUT_DIR="data"
GCP_BUCKET="epicrideweather-maps-tiles"

# Get current date in yyyy-mm-dd format
DATE=$(date +%Y-%m-%d)
OUTPUT_FILE="${OUTPUT_DIR}/planet-${DATE}.pmtiles"

echo "Starting conversion process..."
echo "Input file: ${INPUT_FILE}"
echo "Output file: ${OUTPUT_FILE}"

# Check if input file exists
if [ ! -f "${INPUT_FILE}" ]; then
    echo "Error: Input file ${INPUT_FILE} not found"
    exit 1
fi

# Check if pmtiles CLI is installed
if ! command -v pmtiles &> /dev/null; then
    echo "Error: pmtiles CLI tool is not installed"
    echo "Install it with: brew install pmtiles (macOS) or download from https://github.com/protomaps/go-pmtiles/releases"
    exit 1
fi

# Convert mbtiles to pmtiles
echo "Converting ${INPUT_FILE} to ${OUTPUT_FILE}..."
pmtiles convert "${INPUT_FILE}" "${OUTPUT_FILE}"

# Check if conversion was successful
if [ ! -f "${OUTPUT_FILE}" ]; then
    echo "Error: Conversion failed - output file not created"
    exit 1
fi

echo "Conversion completed successfully"
echo "Output file size: $(du -h ${OUTPUT_FILE} | cut -f1)"

# Upload to GCP bucket
echo "Uploading to GCP bucket gs://${GCP_BUCKET}/..."
gcloud storage cp "${OUTPUT_FILE}" "gs://${GCP_BUCKET}/"

# Verify upload
echo "Verifying upload..."
if gcloud storage ls "gs://${GCP_BUCKET}/planet-${DATE}.pmtiles" &> /dev/null; then
    echo "Upload successful!"
    echo "File available at: gs://${GCP_BUCKET}/planet-${DATE}.pmtiles"
else
    echo "Error: Upload verification failed"
    exit 1
fi

echo "Process completed successfully"
