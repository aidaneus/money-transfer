#!/bin/sh
set -eu
umask 022
base=https://serp-ya.github.io/card-transfer
mkdir -p front/card-transfer/static/js front/card-transfer/static/css
cd front/card-transfer
curl -fsSL "$base/" -o index.html
for file in $(grep -oE 'static/(js|css)/[a-zA-Z0-9._-]+\.(js|css)' index.html | sort -u)
do
    curl -fsSL "$base/$file" -o "$file"
done
cp index.html ../index.html
chmod -R a+rX ../
