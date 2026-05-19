#!/bin/bash

# Root privileges check
if [[ $EUID -ne 0 ]] ; then
  echo "Please run as root"
  exit
fi

# Get total connections count from network manager
connection_count=$(($(sudo nmcli connection show | wc -l) - 1))

if [[ $connection_count -eq 0 ]]; then
    echo "Available connections not found"
    exit
fi
echo "Available connections for setup:"

# Iterate over available connections and show its to user
for ((i = 2; i < $((connection_count + 2)); i++)); do
    echo "$((i - 1))) $(sudo nmcli connection show | sed -n ''"$i"'p')"
done

# Save connection number for setup
read -rp "Choose connection number: " current_connection

# Some sanity checks of connection number
if [[ ! $current_connection =~ [0-9]+ ]]; then
    echo "Connection must be a number"
    exit
fi
if [[ $current_connection -gt $connection_count || $current_connection -lt 1 ]]; then
    echo "Incorrect connection number"
    exit
fi

# Increment connection number because of network manager connection output header
current_connection=$((current_connection + 1))

# Get current connection UUID from network manager
UUID="$(sudo nmcli connection show | sed -n ''"$current_connection"'p' | sed 's/.*\([0-9A-Za-z]\{8\}-[0-9A-Za-z]\{4\}-[0-9A-Za-z]\{4\}-[0-9A-Za-z]\{4\}-[0-9A-Za-z]\{12\}\).*/\1/')"
if [[ $1 == "uuid" ]]; then
    echo "$UUID"
    exit
else
    echo "Current connection UUID: $UUID"
fi

# Get current machine IP
IP=$(hostname -I | awk '{print $1}')
echo "Current IP: $IP"

read -rp "Keep IP address? [Yn]: " ans
if [[ $ans == "n" ]]; then
    read -rp "Enter new IP address: " IP
    # check if specified IP is properly formatted
    if [[ ! $IP =~ ^[0-9]{1,3}.[0-9]{1,3}.[0-9]{1,3}.[0-9]{1,3}$ ]]; then
        echo "Invalid IP"
        exit
    fi
fi

if [[ $ans == "n" ]]; then
    echo "Changing IP address..."
    sudo nmcli connection modify "$UUID" IPv4.address "$IP"/24
    # sudo nmcli connection modify $UUID IPv4.gateway $router
    # sudo nmcli connection modify $UUID IPv4.method manual
    sudo nmcli connection down "$UUID"
    sudo nmcli connection up "$UUID"
fi

echo "Success!"