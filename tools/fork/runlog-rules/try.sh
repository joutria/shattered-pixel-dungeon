#!/bin/bash
# Tries the run log rules (rules.json) against Firebase's own emulator: what must get in and what must not.
# Every line should end in "ok". Usage: try.sh, with java, curl and port 9000 free.
cd "$(dirname "$0")"
JAR=/tmp/firebase-database-emulator.jar; NS=ns=runlog
[ -s $JAR ] || curl -sf -o $JAR https://storage.googleapis.com/firebase-preview-drop/emulator/firebase-database-emulator-v4.11.2.jar || exit 1
java -jar $JAR --host 127.0.0.1 --port 9000 > /tmp/firebase-emulator.log 2>&1 &
trap "kill $!" EXIT
for i in $(seq 30); do curl -s -o /dev/null localhost:9000 && break; sleep 1; done
curl -s -X PUT -H "Authorization: Bearer owner" "localhost:9000/.settings/rules.json?$NS" -d @rules.json; echo

T='{".sv":"timestamp"}'
run(){ echo "\"runs/$1\":{\"log\":\"${3:-CPD-LOG 1 | v1.10.5 (937) | A\\nF1 ~}\",\"at\":${4:-$T},\"gate\":\"$2\"}"; }
gate(){ echo "\"gates/$1\":{\"run\":\"$2\",\"at\":${3:-$T}}"; }
p(){ w=$1; shift; r=$(curl -s -o /dev/null -w '%{http_code}' -X POST -H 'X-HTTP-Method-Override: PATCH' "localhost:9000/.json?$NS" -d "$1"); echo "$w want $2 got $r $([ $r = $2 ] && echo ok || echo BAD)"; }
K=0123456789abcde; L=$(head -c 14985 /dev/zero | tr '\0' x)
p good "{$(run ${K}0 g3),$(gate g3 ${K}0)}" 200
p same_gate_again "{$(run ${K}1 g3),$(gate g3 ${K}1)}" 401
p other_gate "{$(run ${K}1 g7),$(gate g7 ${K}1)}" 200
p overwrite_run "{$(run ${K}1 g4),$(gate g4 ${K}1)}" 401
p no_gate "{$(run ${K}2 g5)}" 401
p reuse_gate_unwritten "{$(run ${K}2 g3)}" 401
p two_runs_one_gate "{$(run ${K}2 g5),$(run ${K}3 g5),$(gate g5 ${K}2)}" 401
p gate_out_of_range "{$(run ${K}2 g10),$(gate g10 ${K}2)}" 401
p bad_key "{$(run zz g5),$(gate g5 zz)}" 401
p old_time "{$(run ${K}2 g5 '' 5),$(gate g5 ${K}2)}" 401
p old_gate_time "{$(run ${K}2 g5),$(gate g5 ${K}2 5)}" 401
p not_a_log "{$(run ${K}2 g5 hello),$(gate g5 ${K}2)}" 401
p too_long "{$(run ${K}2 g5 "CPD-LOG 1 | v1$L$L"),$(gate g5 ${K}2)}" 401
p max_size "{$(run ${K}2 g5 "CPD-LOG 1 | v1$L"),$(gate g5 ${K}2)}" 200
p delete_run "{\"runs/${K}0\":null}" 401
p delete_gate '{"gates/g3":null}' 401
p wipe '{"runs":null}' 401
p elsewhere '{"x":1}' 401
# error reports (ErrorReports.java): their own node and gates, r0 to r4
rep(){ echo "\"reports/$1\":{\"log\":\"${3:-CPD-ERR 1 | v2.7.13 (950) | OVERFLOW\\njava.lang.StackOverflowError}\",\"at\":${4:-$T},\"gate\":\"$2\"}"; }
rgate(){ echo "\"rgates/$1\":{\"run\":\"$2\",\"at\":${3:-$T}}"; }
M=$(head -c 7975 /dev/zero | tr '\0' x)
p report "{$(rep ${K}5 r1),$(rgate r1 ${K}5)}" 200
p report_same_gate "{$(rep ${K}6 r1),$(rgate r1 ${K}6)}" 401
p report_other_gate "{$(rep ${K}6 r4),$(rgate r4 ${K}6)}" 200
p report_gate_out_of_range "{$(rep ${K}7 r5),$(rgate r5 ${K}7)}" 401
p report_through_run_gate "{$(rep ${K}7 g8),$(gate g8 ${K}7)}" 401
p report_not_a_report "{$(rep ${K}7 r2 'CPD-LOG 1 | v2'),$(rgate r2 ${K}7)}" 401
p report_too_long "{$(rep ${K}7 r2 "CPD-ERR 1 | v2$M$M"),$(rgate r2 ${K}7)}" 401
p report_max_size "{$(rep ${K}7 r2 "CPD-ERR 1 | v2$M"),$(rgate r2 ${K}7)}" 200
p run_through_report_gate "{$(run ${K}8 r3),$(rgate r3 ${K}8)}" 401
p delete_report "{\"reports/${K}5\":null}" 401
get(){ echo "$1 want 401 got $2 $([ $2 = 401 ] && echo ok || echo BAD)"; }
get old_game $(curl -s -o /dev/null -w "%{http_code}" -X POST "localhost:9000/runs.json?$NS" -d "{\"log\":\"CPD-LOG 1 | v1\",\"at\":$T}")
for x in runs gates reports rgates ""; do get "read /$x" $(curl -s -o /dev/null -w "%{http_code}" "localhost:9000/$x.json?$NS"); done
curl -s -o /dev/null -X PUT -H "Authorization: Bearer owner" "localhost:9000/gates/g3/at.json?$NS" -d $(( ($(date +%s)-3601)*1000 ))
p gate_after_an_hour "{$(run ${K}4 g3),$(gate g3 ${K}4)}" 200
