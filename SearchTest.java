package org.example.kural;
class SearchTest {
 static void edit(String old,String words,int a,int b,boolean search,String expected){String[] parts=SearchRules.edit(old,words,a,b,search);check((parts[0]+parts[1]).equals(expected));}
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  String c=SearchRules.CHROME,y=SearchRules.YT;
  int address=SearchRules.rank(c,c+":id/url_bar","",false,false);
  check(address>0&&SearchRules.rank(c,"","Search products",false,false)>address);
  check(SearchRules.rank(y,"search_edit_text","",false,false)>0);
  check(SearchRules.rank(c,"","Search",true,true)==0);
  check(SearchRules.rank(c,"","Password search",true,false)==0);
  check(SearchRules.rank(c,"","Write a message",true,false)==0);
  check(SearchRules.rank("unknown","search","",true,false)>0);
  check(SearchRules.rank("com.openai.chatgpt","prompt","Work with ChatGPT",true,false)==0);
  check(SearchRules.secret("app:id/otp_code","")&&SearchRules.secret("","PIN"));
  check(!SearchRules.secret("app:id/input","Message"));
  check(SearchRules.matches("hello","hello",5,5,"notes","notes"));
  check(ActionWords.parse("can you read the text in the picture")[0].equals("read"));
  check(ActionWords.parse("can you select from the voice selection")[1].equals("voice selection"));
  check(SearchRules.dictate("start typing"));
  edit("","search work again",0,0,false,"search work again");
  edit("hello","friend",-1,-1,false,"hello friend");
  edit("hi friend","my",2,2,false,"hi my friend");
  edit("old message","new",3,0,false,"new message");
  edit("old search","new",1,1,true,"new");
  check(SearchRules.matches("a","a",2,2,c,c));
  check(!SearchRules.matches("a","b",2,2,c,c));
  check(!SearchRules.matches("a","a",2,3,c,c));
  check(!SearchRules.matches("a","a",2,2,c,y));
  check(!SearchRules.matches("","",2,2,c,c));
  check(SearchRules.close("close chrome")&&SearchRules.close("go home")&&SearchRules.close("close app"));
  check(SearchRules.named("close chrome")==5);
  check(SearchRules.submit("search")&&!SearchRules.submit("type"));
  check(SearchRules.dictate("type")&&!SearchRules.dictate("search"));
  System.out.println("Search field selection, sensitive-field exclusion, submit checks and voice routes passed");
 }
}
