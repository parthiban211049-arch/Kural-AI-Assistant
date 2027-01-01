package org.example.kural;
import android.app.*;
import android.content.*;
import android.widget.*;
import android.view.*;
final class Profile {
 static SharedPreferences store(Context c){return c.getSharedPreferences("memory51",0);}
 static String get(Context c){try{return Vault.read(store(c));}catch(Exception e){return "";}}
 static void edit(Activity a){
  EditText text=new EditText(a);text.setHint("Goals, nickname, reply preferences. No private details.");text.setMinLines(3);text.setMaxLines(7);text.setSaveEnabled(false);
  text.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
  text.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(600)});text.setText(get(a));
  AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Personal memory").setMessage("Encrypted on this phone. Sharing is off by default. Check Include memory in a draft or enable Gemini memory in setup. Never enter credentials.")
   .setView(text).setNegativeButton("Cancel",null).setNeutralButton("Forget",(d,w)->store(a).edit().clear().apply()).setPositiveButton("Save",(d,w)->{
    try{String s=text.getText().toString().trim();if(s.isEmpty())store(a).edit().clear().apply();else if(SearchRules.secret("",s))throw new Exception();else Vault.save(store(a),s);}
    catch(Exception e){Toast.makeText(a,"Not saved. Check for sensitive details or unavailable storage.",1).show();}
   }).create();
  dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);dialog.show();
 }
}
