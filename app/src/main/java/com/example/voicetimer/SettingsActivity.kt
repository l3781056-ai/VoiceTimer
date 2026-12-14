package com.example.voicetimer

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.*

class SettingsActivity:Activity(){
 companion object{
  const val P="VoiceTimerPrefs"
  const val MUSIC="setting_music_type"
  const val CHIME="setting_clock_chime_mode"
  const val INTERVAL="setting_interval_remind_mode"
  const val REMIND_3M="setting_remind_every_3m"
  const val REMIND_5M="setting_remind_every_5m"
  const val REMIND_LAST_3M="setting_remind_last_3m"
  const val TOTAL_WORK_SECONDS="total_work_seconds"
  const val TOTAL_WORK_COUNT="total_work_count"
 }
 private var previewRing:Ringtone?=null
 private val handler=Handler(Looper.getMainLooper())
 private val stopPreviewRunnable=Runnable{stopPreview()}

 private fun stopPreview(){
  handler.removeCallbacks(stopPreviewRunnable)
  try{previewRing?.stop()}catch(_:Exception){}
  previewRing=null
 }

 private fun playPreview(type:Int){
  stopPreview()
  try{
   val uri=RingtoneManager.getDefaultUri(type)
    ?:RingtoneManager.getActualDefaultRingtoneUri(this,type)
    ?:RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    ?:RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
    ?:RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
   if(uri==null){
    Toast.makeText(this,"找不到系統預設鈴聲",Toast.LENGTH_SHORT).show()
    return
   }
   val r=RingtoneManager.getRingtone(applicationContext,uri)
   if(r==null){
    Toast.makeText(this,"無法載入此鈴聲",Toast.LENGTH_SHORT).show()
    return
   }
   if(Build.VERSION.SDK_INT>=21){
    r.audioAttributes=AudioAttributes.Builder()
     .setUsage(AudioAttributes.USAGE_ALARM)
     .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
     .build()
   }
   previewRing=r
   r.play()
   handler.postDelayed(stopPreviewRunnable,3000L)
  }catch(e:Exception){
   Toast.makeText(this,"預覽播放失敗：${e.message}",Toast.LENGTH_SHORT).show()
  }
 }

 override fun onCreate(b:Bundle?){
  super.onCreate(b)
  val p=getSharedPreferences(P,MODE_PRIVATE)
  val scrollView=ScrollView(this).apply{setBackgroundColor(Color.BLACK)}
  val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(30,25,30,25);setBackgroundColor(Color.BLACK)}
  val mint=Color.parseColor("#66FFB2")
  val mintList=ColorStateList.valueOf(mint)

  val title=TextView(this).apply{text="計時器設定";textSize=26f;setTextColor(mint);gravity=Gravity.CENTER}
  root.addView(title)

  fun label(s:String){root.addView(TextView(this).apply{text=s;textSize=18f;setTextColor(mint);setPadding(0,22,0,8)})}
  fun rb(s:String)=RadioButton(this).apply{text=s;textSize=18f;setTextColor(Color.WHITE);buttonTintList=mintList;setPadding(12,12,12,12)}
  fun cb(s:String)=CheckBox(this).apply{text=s;textSize=18f;setTextColor(Color.WHITE);buttonTintList=mintList;setPadding(12,14,12,14)}

  label("剩餘時間提醒（可複選，全不選即關閉）")
  val hasNewPrefs=p.contains(REMIND_3M)||p.contains(REMIND_5M)||p.contains(REMIND_LAST_3M)
  val legacyMode=p.getInt(INTERVAL,2)
  val cb3=cb("每 3 分鐘提醒").apply{isChecked=if(hasNewPrefs)p.getBoolean(REMIND_3M,false)else legacyMode==1}
  val cb5=cb("每 5 分鐘提醒").apply{isChecked=if(hasNewPrefs)p.getBoolean(REMIND_5M,false)else legacyMode==2}
  val cbLast3=cb("最後剩餘 3 分鐘提醒").apply{isChecked=if(hasNewPrefs)p.getBoolean(REMIND_LAST_3M,false)else false}
  root.addView(cb3)
  root.addView(cb5)
  root.addView(cbLast3)
  root.addView(Button(this).apply{text="全部關閉提醒";setOnClickListener{cb3.isChecked=false;cb5.isChecked=false;cbLast3.isChecked=false}})

  label("時間到的聲音")
  val mg=RadioGroup(this);val ma=rb("預設鬧鐘聲");val mn=rb("通知鈴聲");val mr=rb("手機來電鈴聲")
  mg.addView(ma);mg.addView(mn);mg.addView(mr)
  when(p.getInt(MUSIC,0)){1->mn.isChecked=true;2->mr.isChecked=true;else->ma.isChecked=true}
  mg.setOnCheckedChangeListener{_,checkedId->
   val type=when(checkedId){mn.id->RingtoneManager.TYPE_NOTIFICATION;mr.id->RingtoneManager.TYPE_RINGTONE;else->RingtoneManager.TYPE_ALARM}
   playPreview(type)
  }
  root.addView(mg)
  root.addView(Button(this).apply{text="🔊 預覽結束聲音（播 3 秒）";setOnClickListener{
   val type=when(mg.checkedRadioButtonId){mn.id->RingtoneManager.TYPE_NOTIFICATION;mr.id->RingtoneManager.TYPE_RINGTONE;else->RingtoneManager.TYPE_ALARM}
   playPreview(type)
  }})

  label("現實鐘點報時")
  val cg=RadioGroup(this);val c0=rb("關閉");val c1=rb("每小時");val c2=rb("每 30 分鐘");val c3=rb("每 15 分鐘")
  cg.addView(c0);cg.addView(c1);cg.addView(c2);cg.addView(c3)
  when(p.getInt(CHIME,0)){1->c1.isChecked=true;2->c2.isChecked=true;3->c3.isChecked=true;else->c0.isChecked=true}
  root.addView(cg)

  label("累計統計")
  val statsText=TextView(this).apply{setTextColor(Color.WHITE);textSize=16f;setPadding(0,5,0,5)}
  fun updateStatsDisplay(){
   val totalSecs=p.getLong(TOTAL_WORK_SECONDS,0L)
   val totalCnt=p.getLong(TOTAL_WORK_COUNT,0L)
   val minutes=totalSecs/60
   statsText.text="累計: ${minutes}分 (${totalCnt}次)"
  }
  updateStatsDisplay()
  root.addView(statsText)

  root.addView(Button(this).apply{text="重置累計";setOnClickListener{p.edit().putLong(TOTAL_WORK_SECONDS,0L).putLong(TOTAL_WORK_COUNT,0L).apply();updateStatsDisplay()}})

  root.addView(Button(this).apply{text="儲存並返回";textSize=18f;setOnClickListener{
   stopPreview()
   val im=when{cb3.isChecked->1;cb5.isChecked->2;else->0}
   val mm=when(mg.checkedRadioButtonId){mn.id->1;mr.id->2;else->0}
   val cm=when(cg.checkedRadioButtonId){c1.id->1;c2.id->2;c3.id->3;else->0}
   p.edit()
    .putBoolean(REMIND_3M,cb3.isChecked)
    .putBoolean(REMIND_5M,cb5.isChecked)
    .putBoolean(REMIND_LAST_3M,cbLast3.isChecked)
    .putInt(INTERVAL,im)
    .putInt(MUSIC,mm)
    .putInt(CHIME,cm)
    .apply()
   finish()
  }})

  scrollView.addView(root)
  setContentView(scrollView)
 }

 override fun onPause(){
  super.onPause()
  stopPreview()
 }

 override fun onDestroy(){
  stopPreview()
  super.onDestroy()
 }
}
