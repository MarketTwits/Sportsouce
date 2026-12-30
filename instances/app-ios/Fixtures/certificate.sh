#!/bin/bash
# This directory must be temporary. Never install this CA on the host.
set -euo pipefail
umask 077
cd "$1"
test ! -e ca.key && test ! -e server.key || exit 1
openssl req -x509 -newkey rsa:2048 -nodes -days 2 -subj '/CN=SportSauce Temporary Simulator CA' \
  -addext 'basicConstraints=critical,CA:TRUE,pathlen:0' -addext 'keyUsage=critical,keyCertSign,cRLSign' \
  -keyout ca.key -out ca.pem
openssl req -new -newkey rsa:2048 -nodes -subj '/CN=127.0.0.1' -keyout server.key -out server.csr
cat > server.ext <<'EOF'
basicConstraints=critical,CA:FALSE
subjectAltName=IP:127.0.0.1
keyUsage=critical,digitalSignature,keyEncipherment
extendedKeyUsage=serverAuth
EOF
openssl x509 -req -in server.csr -CA ca.pem -CAkey ca.key -CAcreateserial -days 1 -sha256 \
  -extfile server.ext -out server.pem
rm ca.key
