import json
from replies import replies
with open('Reply.java','w') as f:
 f.write('package org.example.kural;\nfinal class Reply {\n')
 for key,(status,en,ta) in replies.items():f.write(' static final String '+key+'='+json.dumps(status)+';\n')
 f.write(' static String clip(String status){switch(status){\n')
 for key in replies:f.write(' case '+key+': return "'+key+'";\n')
 f.write(''' default:return null;}}
 static String unknown(String words,int misses){
  if(words.matches("(open|close)( .*)?"))return appName;
  return misses>0?examples:repeat;
 }
 static String cloudError(Exception e){
  if(e instanceof java.net.SocketTimeoutException)return timeout;
  if(e instanceof java.net.UnknownHostException||e instanceof java.net.ConnectException||e instanceof java.net.NoRouteToHostException)return network;
  String m=e.getMessage();
  if("HTTP 401".equals(m)||"HTTP 403".equals(m))return auth;
  if("HTTP 429".equals(m))return limit;
  return provider;
 }
}
''')

with open('Spoken.java','w') as f:
 f.write('package org.example.kural;\nfinal class Spoken {\n static String translate(String s,boolean ta){switch(s){\n')
 for key,(_,en,tamil) in replies.items():
  f.write('case Reply.'+key+':return ta?'+json.dumps(tamil,ensure_ascii=False)+':'+json.dumps(en)+';\n')
 f.write('default:return s;}}\n}\n')
