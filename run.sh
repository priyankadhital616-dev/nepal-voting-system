#!/bin/bash
cd "$(dirname "$0")"
javac -d out *.java && java -cp out Main
