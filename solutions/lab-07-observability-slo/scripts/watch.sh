#!/bin/sh
# Prints the SLI over both windows and every active alert, every 5 seconds. Stop with Ctrl-C.
P=http://prometheus:9090
q() { promtool query instant "$P" "$1" 2>/dev/null; }
num() { q "$1" | sed -n 's/.*=> \([^ ]*\) @.*/\1/p' | head -1; }
while true; do
  short=$(num 'round(slo:checkout_errors:ratio_rate25s, 0.001)')
  long=$(num 'round(slo:checkout_errors:ratio_rate5m, 0.001)')
  alerts=$(q 'ALERTS' | sed -n 's/.*alertname="\([^"]*\)".*alertstate="\([^"]*\)".*/\1=\2/p' | sort | tr '\n' ' ')
  echo "$(date +%T)  bad 25s=${short:--}  5m=${long:--}  ${alerts:-no alerts}"
  sleep 5
done
