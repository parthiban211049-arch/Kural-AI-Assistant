set -eu
mkdir -p deps out/test
test -f deps/testjson.jar || curl -fsSL https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar -o deps/testjson.jar
if command -v javac >/dev/null; then compiler=(javac -encoding UTF-8); else compiler=(java -jar "$ECJ" -proc:none -1.8);fi
"${compiler[@]}" -classpath deps/testjson.jar -d out/test VoicePolicy.java DiagnosticReport.java AgentPlan.java VoiceTurn.java PhonePlan.java Commands.java WakeRules.java VoiceMode.java Gemini.java Conversation.java LocalVoice.java LaunchPolicy.java Reply.java Navigation.java ActionWords.java SearchRules.java tests/*.java
for test in Test WakeTest ChatTest SoundTest LaunchTest SearchTest ReplyTest NavTest FriendTest GeminiTest ControlTest PhonePlanTest VoiceTurnTest AgentTest DiagnosticTest VoicePolicyTest; do java -cp out/test:deps/testjson.jar org.example.kural.$test; done
