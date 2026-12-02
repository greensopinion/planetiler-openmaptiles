#!/bin/zsh

set -e

export SCRIPT_DIR=${0:a:h}

export JAVA_HOME=/opt/homebrew/opt/openjdk@25
export PATH=$JAVA_HOME/bin:$PATH

mvn clean package -DskipTests && java -Xmx40G -jar target/*with-deps.jar --force --download --building-merge-z13=false --area=planet --maxzoom=14 --threads=16 --refresh-sources --exclude-layers=housenumber --building-hide-outlines-with-parts
