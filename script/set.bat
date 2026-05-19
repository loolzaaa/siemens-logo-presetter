@echo off
-Djdk.tls.client.protocols="TLSv1.2" -Djsse.enableSNIExtension="false" -Djava.security.properties=custom.security -jar siemens-logo-presetter-0.0.1.jar set --ip 192.168.1.1 --set-ip 192.168.2.123 --set-mask 255.255.255.0 --set-gateway 192.168.1.1
pause