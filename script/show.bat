@echo off
java -Djdk.tls.client.protocols="TLSv1.2" -Djsse.enableSNIExtension="false" -Djava.security.properties=custom.security -jar siemens-logo-presetter-0.0.1.jar show --ip 192.168.1.1
pause