package com.watchfacebridge.preview;
import android.graphics.Bitmap;import android.graphics.Typeface;import android.graphics.drawable.GradientDrawable;import android.view.*;import android.content.res.ColorStateList;import android.Manifest;import android.app.*;import android.bluetooth.*;import android.bluetooth.le.*;import android.content.*;import android.content.pm.PackageManager;import android.net.Uri;import android.os.*;import android.widget.*;import java.io.*;import java.util.*;
public class MainActivity extends Activity {
 static final int ZIP=21, PERMISSION=22, FACE=23, SCAN_PERMISSION=24;TextView status,faceStatus,deviceStatus,authStatus; ImageView previewImage; LinearLayout setup; Button setupToggle;Button pick,challenge,facePick,install,refresh;Spinner devices;ArrayList<BluetoothDevice> bandList=new ArrayList<>();Uri archive,face;boolean busy=false,archiveVerified=false;String faceId=null;MultiFace.Info faceInfo=null;int faceBytes=0;volatile BluetoothSocket socket;
 final BandDevices.Roster roster=new BandDevices.Roster();
 final Map<String,BluetoothDevice> discovered=new LinkedHashMap<>();
 final ArrayList<BandDevices.Candidate> candidates=new ArrayList<>();
 Button scan; String verifiedAddress=null; boolean scanning=false, destroyed=false;
 BluetoothLeScanner scanner; ScanCallback scanCallback; final Handler scanHandler=new Handler(Looper.getMainLooper());
 final Runnable scanTimeout=()->stopScan("掃描完成");
 static final UUID SPP=UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");


 Button collect;
 void collectFace(){if(busy||faceId==null||(face==null&&historyKey==null))return;final Uri u=face;final String k=historyKey,n=faceName;busy=true;update();status.setText("正在收藏錶面…");new Thread(()->{String stored=null;try(InputStream in=openFace(u,k)){byte[] b=MultiFace.read(in);stored=history.saveImported(b,n,System.currentTimeMillis());}catch(Exception ignored){}final String result=stored;runOnUiThread(()->{busy=false;status.setText(result!=null?"已收藏至我的錶面（未傳輸）。":"收藏失敗，請檢查檔案及手機空間。");update();});}).start();}

 FaceHistory history; Button myFaces; String historyKey=null,faceName=null;
 InputStream openFace(Uri uri,String key)throws IOException{if(key!=null)return new ByteArrayInputStream(history.read(key));return getContentResolver().openInputStream(uri);}
 String displayName(Uri uri){try(android.database.Cursor c=getContentResolver().query(uri,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())return c.getString(0);}catch(Exception ignored){}return "自訂錶面.face";}
 void showHistory(){if(busy)return;busy=true;update();status.setText("讀取本機已上傳錶面…");new Thread(()->{List<FaceHistory.Entry> entries=history.list();ArrayList<MultiFace.Info> thumbs=new ArrayList<>();for(FaceHistory.Entry e:entries){try{thumbs.add(MultiFace.inspect(history.read(e.key)));}catch(Exception ex){thumbs.add(null);}}runOnUiThread(()->{busy=false;update();status.setText(entries.isEmpty()?"尚未收藏或上傳錶面。":"已讀取本機錶面庫。");LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(16),dp(8),dp(16),dp(16));ScrollView scroll=new ScrollView(this);scroll.addView(box);if(entries.isEmpty())add(box,label("可以先收藏喜歡的錶面，或等實機安裝成功後自動記錄。",15,MUTED,false),0);AlertDialog dialog=new AlertDialog.Builder(this).setTitle("我的錶面").setView(scroll).setNegativeButton("關閉",null).create();for(int i=0;i<entries.size();i++){FaceHistory.Entry e=entries.get(i);MultiFace.Info info=thumbs.get(i);if(info==null)continue;LinearLayout row=new LinearLayout(this);row.setOrientation(0);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(10),dp(8),dp(10),dp(8));row.setBackground(shape(PALE,13));ImageView iv=new ImageView(this);iv.setImageBitmap(Bitmap.createBitmap(info.pixels,info.width,info.height,Bitmap.Config.ARGB_8888));iv.setScaleType(ImageView.ScaleType.FIT_CENTER);row.addView(iv,new LinearLayout.LayoutParams(dp(42),dp(106)));LinearLayout words=new LinearLayout(this);words.setOrientation(1);words.setPadding(dp(12),0,0,0);row.addView(words,new LinearLayout.LayoutParams(0,-2,1));add(words,label(e.name,15,INK,true),0);add(words,label(e.model+" · "+String.format(Locale.TAIWAN,"%.1f KB",e.size/1024.0),12,MUTED,false),4);add(words,label((e.verified?"已上傳：":"已收藏：")+java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT,Locale.TAIWAN).format(new Date(e.time)),12,MUTED,false),4);row.setOnClickListener(v->{historyKey=e.key;faceName=e.name;face=null;faceId=null;faceInfo=null;dialog.dismiss();checkFace();});add(box,row,8);}dialog.show();});}).start();}

 static final int INK=0xff182c32,MUTED=0xff567077,TEAL=0xff007f80,PALE=0xffe6f5f3,WHITE=0xffffffff,BG=0xfff2f6f5;
 int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+0.5f);}
 GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 TextView label(String t,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);v.setLineSpacing(dp(2),1);return v;}
 void add(LinearLayout box,View v,int top){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(top);box.addView(v,p);}
 LinearLayout card(LinearLayout parent){LinearLayout b=new LinearLayout(this);b.setOrientation(1);b.setPadding(dp(16),dp(15),dp(16),dp(15));b.setBackground(shape(WHITE,20));b.setElevation(dp(2));add(parent,b,14);return b;}
 Button action(String text,boolean primary){Button b=new Button(this);b.setText(text);b.setTextSize(15);b.setAllCaps(false);b.setMinHeight(dp(48));b.setPadding(dp(15),dp(10),dp(15),dp(10));b.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},new int[]{0xff98aaa9,primary?WHITE:TEAL}));android.graphics.drawable.StateListDrawable st=new android.graphics.drawable.StateListDrawable();st.addState(new int[]{-android.R.attr.state_enabled},shape(0xffe5eceb,13));st.addState(new int[]{},shape(primary?TEAL:PALE,13));b.setBackground(st);return b;}
 void help(){new AlertDialog.Builder(this).setTitle("首次設定與安裝").setMessage("1. 使用小米健康完成手環配對，不要解除配對。\n\n2. 在小米健康的「我的 → 關於」連續點擊標誌，依畫面指示匯出官方紀錄 ZIP。\n\n3. 返回錶面工坊，選擇已配對手環並匯入 ZIP。資料僅在手機本機處理，不顯示或上傳金鑰。\n\n4. 匯入 AI 製作的 Band 9 Lua .face 檔案。傳輸前暫停小米健康的附近裝置連線，等候約 15 秒。\n\n5. 安裝後手環會自動套用錶面，請恢復小米健康權限與同步。").setPositiveButton("了解",null).show();}
 @Override public void onCreate(Bundle state){
  super.onCreate(state);history=new FaceHistory(new File(getFilesDir(),"watchface-history"));getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
  ScrollView scr=new ScrollView(this);scr.setFillViewport(true);scr.setBackgroundColor(BG);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(18),dp(16),dp(18),dp(24));scr.addView(l);setContentView(scr);
  add(l,label("錶面工坊",30,INK,true),0);add(l,label("WATCHFACE WORKSHOP  ·  v0.6.0 Beta",11,TEAL,true),4);add(l,label("讓你的手環，換上自己的風格。",15,MUTED,false),6);
  LinearLayout device=card(l);add(device,label("01  手環連線",18,INK,true),0);deviceStatus=label("尚未辨識手環",14,MUTED,false);add(device,deviceStatus,6);devices=new Spinner(this);devices.setContentDescription("已配對手環");devices.setMinimumHeight(dp(42));add(device,devices,4);refresh=action("尋找已配對手環",false);refresh.setOnClickListener(v->refresh());add(device,refresh,5);scan=action("掃描附近手環（唯讀）",false);scan.setOnClickListener(v->requestScan());add(device,scan,5);devices.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int i,long id){selectionChanged();}public void onNothingSelected(AdapterView<?> p){selectionChanged();}});
  authStatus=label("尚未匯入本機授權資料",13,MUTED,false);add(device,authStatus,10);setupToggle=action("首次設定與授權",false);add(device,setupToggle,7);setup=new LinearLayout(this);setup.setOrientation(1);add(device,setup,7);
  add(setup,label("保留小米健康配對。匯入官方紀錄 ZIP，驗證本機授權。不會上傳紀錄或金鑰。",13,MUTED,false),0);
  Button guide=action("查看首次設定步驟",false);guide.setOnClickListener(v->help());add(setup,guide,7);pick=action("匯入授權紀錄 ZIP",false);pick.setOnClickListener(v->choose(ZIP));add(setup,pick,7);
  challenge=action("測試藍牙連線（不寫入）",false);challenge.setEnabled(false);challenge.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("測試連線").setMessage("請先暫停小米健康的附近裝置連線，等候約 15 秒。測試不會安裝任何錶面。").setNegativeButton("取消",null).setPositiveButton("開始測試",(d,w)->run(false,false)).show());add(setup,challenge,7);setup.setVisibility(View.GONE);setupToggle.setOnClickListener(v->setup.setVisibility(setup.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE));
  LinearLayout faceCard=card(l);add(faceCard,label("02  自訂錶面",18,INK,true),0);add(faceCard,label("匯入 AI 編譯完成的 .bin 或 .face 檔案",13,MUTED,false),5);
  LinearLayout previewBox=new LinearLayout(this);previewBox.setOrientation(1);previewBox.setGravity(Gravity.CENTER);previewBox.setPadding(dp(12),dp(12),dp(12),dp(12));previewBox.setBackground(shape(0xff142a33,18));add(faceCard,previewBox,12);
  previewImage=new ImageView(this);previewImage.setContentDescription("錶面預覽");previewImage.setScaleType(ImageView.ScaleType.FIT_CENTER);previewBox.addView(previewImage,new LinearLayout.LayoutParams(dp(88),dp(224)));previewImage.setVisibility(View.GONE);
  faceStatus=label("尚未選擇錶面",14,WHITE,false);faceStatus.setGravity(Gravity.CENTER);add(previewBox,faceStatus,5);
  facePick=action("匯入 .bin／.face 錶面",false);facePick.setOnClickListener(v->choose(FACE));add(faceCard,facePick,10);myFaces=action("我的錶面",false);myFaces.setOnClickListener(v->showHistory());add(faceCard,myFaces,7);collect=action("收藏目前錶面（不傳輸）",false);collect.setOnClickListener(v->collectFace());add(faceCard,collect,7);
  install=action("安裝錶面",true);install.setEnabled(false);install.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("安裝並套用這款錶面？").setMessage("目標：已配對 Xiaomi Smart Band 9。\n\n請先暫停小米健康附近裝置連線，等候約 15 秒。安裝成功後手環會自動套用新錶面，並記錄到我的錶面。若選取已收藏的舊錶面，且相同編號仍在手環，會嘗試直接套用該編號（不比對手環內部檔案內容）。不主動刪除其他錶面。需要足夠空間。").setNegativeButton("取消",null).setPositiveButton("安裝",(d,w)->run(true,false)).show());add(faceCard,install,10);
  status=label("請先完成手環與本機授權設定。",14,MUTED,false);add(faceCard,status,9);
  LinearLayout compat=card(l);add(compat,label("支援與相容性",17,INK,true),0);add(compat,label("品牌：Xiaomi 小米\n已實機驗證：Smart Band 9 NFC（韌體 2.3.98）\n已實機傳輸格式：Band 9 原生 Lua .face（192 × 490）\nBand 7–11 標準版：Beta 裝置辨識與原生錶面匯入、預覽、收藏。\n7、8、10、11：尚未驗證實機傳輸，僅本機使用。\nPro／Active 等未確認型號：暫不開放。",14,MUTED,false),7);add(compat,label("不需要 Notify、開發者選項或網路權限。小米健康請保留，用於健康資料同步。",13,TEAL,false),9);
  if(Build.VERSION.SDK_INT<31||checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED)refresh();else update();
 }

 void choose(int req){if(busy||scanning||(req==ZIP&&!eligibleBand9()))return;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,req);}
 BluetoothAdapter adapter(){BluetoothManager m=(BluetoothManager)getSystemService(BLUETOOTH_SERVICE);return m==null?null:m.getAdapter();}
 boolean connectAllowed(){return Build.VERSION.SDK_INT<31||checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED;}
 String selectedAddress(){BluetoothDevice d=selected();try{return d==null?null:d.getAddress();}catch(SecurityException ex){return null;}}
 BandDevices.Model selectedModel(){int i=devices.getSelectedItemPosition();return i>=0&&i<candidates.size()?candidates.get(i).model:BandDevices.Model.UNKNOWN;}
 boolean selectedBonded(){try{BluetoothDevice d=selected();return d!=null&&d.getBondState()==BluetoothDevice.BOND_BONDED;}catch(SecurityException ex){return false;}}
 boolean eligibleBand9(){try{return BandDevices.canUseBand9(selectedModel(),selectedBonded())&&BandDevices.identify(selected().getName())==BandDevices.Model.BAND9;}catch(Exception ex){return false;}}
 boolean authorizedBand9(){return eligibleBand9()&&archiveVerified&&BandDevices.authorized(selectedModel(),selectedBonded(),selectedAddress(),verifiedAddress);}
 void selectionChanged(){
  if(!Objects.equals(selectedAddress(),verifiedAddress)){archiveVerified=false;verifiedAddress=null;}
  if(selectedModel()!=BandDevices.Model.BAND9&&selectedModel()!=BandDevices.Model.UNKNOWN){authStatus.setText(BandDevices.label(selectedModel())+"：僅辨識及本機匯入，授權與安裝尚未開放");setup.setVisibility(View.GONE);}
  else if(!eligibleBand9()){authStatus.setText("請先確認 Band 9 已在系統配對");setup.setVisibility(View.GONE);}
  else authStatus.setText(authorizedBand9()?"授權資料已確認（本機）":"尚未匯入本機授權資料");
  update();
 }
 void observe(BluetoothDevice d,String advertised,int source){
  if(d==null)return;
  try{String name=advertised; if(BandDevices.identify(name)==BandDevices.Model.UNKNOWN)name=d.getName();
   String address=d.getAddress();int flags=source;if(d.getBondState()==BluetoothDevice.BOND_BONDED)flags|=BandDevices.BONDED;
   if(roster.observe(address,name,flags))discovered.put(address,d);
  }catch(SecurityException ignored){}
 }
 void renderRoster(String note){
  String previous=selectedAddress();bandList.clear();candidates.clear();ArrayList<String> labels=new ArrayList<>();
  int preferred=0;
  for(BandDevices.Candidate c:roster.entries()){
   BluetoothDevice d=discovered.get(c.address);if(d==null)continue;
   if(c.address.equals(previous))preferred=labels.size();
   bandList.add(d);candidates.add(c);
   String model=BandDevices.label(c.model)+(c.model==BandDevices.Model.BAND9?"":" 測試");
   String tail=c.address.length()>5?c.address.substring(c.address.length()-5):"";
   labels.add(c.name+" · "+model+" · "+c.stateLabel()+" ("+tail+")");
  }
  devices.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,labels));
  if(!labels.isEmpty())devices.setSelection(preferred);
  deviceStatus.setText(note+"；"+(labels.isEmpty()?"尚未辨識手環，可掃描附近裝置。":"已辨識 "+labels.size()+" 個候選。辨識不等於傳輸連線。"));
  selectionChanged();
 }
 void refresh(){if(busy||scanning)return;if(!connectAllowed()){requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},PERMISSION);return;}
  archiveVerified=false;verifiedAddress=null;roster.clear();discovered.clear();
  try{BluetoothAdapter a=adapter();if(a==null||!a.isEnabled())throw new IOException();
   for(BluetoothDevice d:a.getBondedDevices())observe(d,null,BandDevices.BONDED);
   BluetoothManager m=(BluetoothManager)getSystemService(BLUETOOTH_SERVICE);
   try{for(BluetoothDevice d:m.getConnectedDevices(BluetoothProfile.GATT))observe(d,null,BandDevices.CONNECTED);}catch(Exception ignored){}
   renderRoster("系統裝置清單已更新"); status.setText("請先選擇手環；傳輸僅開放已授權的 Band 9。");
  }catch(Exception e){roster.clear();discovered.clear();renderRoster("藍牙未開啟或尚未授權");}update();
 }
 void requestScan(){
  if(busy||scanning)return;
  if(Build.VERSION.SDK_INT<31){deviceStatus.setText("Android 11 或更早版本僅提供系統裝置清單，不要求位置權限。");return;}
  if(!connectAllowed()||checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.BLUETOOTH_SCAN},SCAN_PERMISSION);return;}
  startScan();
 }
 void startScan(){
  if(busy||scanning||destroyed)return;
  refresh();
  try{BluetoothAdapter a=adapter();scanner=a==null?null:a.getBluetoothLeScanner();if(scanner==null)throw new IOException();
   scanning=true;deviceStatus.setText("掃描附近手環（8 秒，不建立連線）…");update();
   scanCallback=new ScanCallback(){
    @Override public void onScanResult(int type,ScanResult result){if(!scanning||destroyed)return;String name=result.getScanRecord()==null?null:result.getScanRecord().getDeviceName();observe(result.getDevice(),name,BandDevices.NEARBY);}
    @Override public void onScanFailed(int code){if(scanning&&!destroyed)stopScan("掃描未完成（"+code+"）");}
   };
   scanner.startScan(Collections.emptyList(),new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),scanCallback);
   scanHandler.postDelayed(scanTimeout,8000);
  }catch(Exception e){stopScan("掃描無法開始");}
 }
 void stopScan(String note){
  scanHandler.removeCallbacks(scanTimeout);
  try{if(scanner!=null&&scanCallback!=null)scanner.stopScan(scanCallback);}catch(Exception ignored){}
  scanner=null;scanCallback=null;scanning=false;
  if(!destroyed){renderRoster(note);update();}
 }
 void update(){boolean idle=!busy&&!scanning;boolean ready=idle&&archive!=null&&authorizedBand9();challenge.setEnabled(ready);install.setEnabled(ready&&(face!=null||historyKey!=null)&&faceId!=null&&faceInfo!=null&&faceInfo.writable(selectedModel()));pick.setEnabled(idle&&eligibleBand9());facePick.setEnabled(idle);refresh.setEnabled(idle);scan.setEnabled(idle);devices.setEnabled(idle);setupToggle.setEnabled(idle&&eligibleBand9());myFaces.setEnabled(idle);collect.setEnabled(idle&&faceId!=null&&faceInfo!=null&&(face!=null||historyKey!=null)); if(faceInfo!=null)renderFaceStatus();}
 @Override public void onRequestPermissionsResult(int req,String[] p,int[] grant){super.onRequestPermissionsResult(req,p,grant);if(req==PERMISSION&&grant.length>0&&grant[0]==PackageManager.PERMISSION_GRANTED)refresh();if(req==SCAN_PERMISSION){if(connectAllowed()&&Build.VERSION.SDK_INT>=31&&checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN)==PackageManager.PERMISSION_GRANTED)startScan();else deviceStatus.setText("未允許附近裝置掃描；可使用系統已配對清單。");}}
 @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(result!=RESULT_OK||data==null)return;if(req==ZIP){archive=data.getData();archiveVerified=false;checkArchive();}else if(req==FACE){face=data.getData();historyKey=null;faceName=displayName(face);faceId=null;faceInfo=null;checkFace();}}
 BluetoothDevice selected(){int i=devices.getSelectedItemPosition();return i>=0&&i<bandList.size()?bandList.get(i):null;}
 void checkArchive(){BluetoothDevice d=selected();if(d==null||archive==null||!eligibleBand9()){msg("Select a paired Band 9 first.");update();return;}Uri uri=archive;busy=true;update();msg("Checking ZIP locally...");new Thread(()->{byte[] key=null;boolean good=false;try(InputStream in=getContentResolver().openInputStream(uri)){key=LogKey.find(in,d.getAddress());good=key!=null;}catch(Exception ignored){}finally{if(key!=null)Arrays.fill(key,(byte)0);}final boolean result=good;runOnUiThread(()->{busy=false;verifiedAddress=result?d.getAddress():null;archiveVerified=result&&Objects.equals(selectedAddress(),verifiedAddress);authStatus.setText(result?"授權資料已確認（本機）":"找不到相符的授權資料");status.setText(result?"可以匯入錶面並安裝。":"請重新匯入正確的官方紀錄。");if(result)setup.setVisibility(View.GONE);update();});}).start();}
 void renderFaceStatus(){
  if(faceInfo==null)return;
  BandDevices.Model m=selectedModel();
  String compatibility=m==BandDevices.Model.UNKNOWN?"尚未選擇裝置":faceInfo.matches(m)?(faceInfo.writable(m)?"格式相符，仍需本機授權":"可能相符，實機未驗證，僅收藏"):"所選手環與檔案格式不符";
  faceStatus.setText(faceInfo.label()+"  ·  "+String.format(Locale.TAIWAN,"%.1f KB",faceBytes/1024.0)+"\n"+compatibility);
 }
 void checkFace(){Uri uri=face;String key=historyKey;faceId=null;faceInfo=null;busy=true;update();new Thread(()->{MultiFace.Info meta=null;int size=0;try(InputStream in=openFace(uri,key)){byte[] bytes=MultiFace.read(in);meta=MultiFace.inspect(bytes);size=bytes.length;}catch(Exception ignored){}final MultiFace.Info info=meta;final int n=size;runOnUiThread(()->{busy=false;faceInfo=info;faceBytes=n;faceId=info==null?null:info.id;previewImage.setVisibility(info!=null?View.VISIBLE:View.GONE);previewImage.setImageBitmap(info!=null?Bitmap.createBitmap(info.pixels,info.width,info.height,Bitmap.Config.ARGB_8888):null);if(info==null)faceStatus.setText("不支援的檔案或格式錯誤");else renderFaceStatus();update();});}).start();}
 void msg(String s){runOnUiThread(()->status.setText(UiCopy.status(s)));}
 void run(boolean write,boolean switchOn){if(busy||scanning||archive==null||!authorizedBand9()||(write&&(faceInfo==null||!faceInfo.writable(selectedModel()))))return;BluetoothDevice d=selected();if(d==null)return;Uri au=archive,fu=face;String expected=faceId,hkey=historyKey,name=faceName;busy=true;update();new Thread(()->{byte[] key=null;Timer timer=new Timer(true);String stage="ZIP";try{
  try(InputStream in=getContentResolver().openInputStream(au)){key=LogKey.find(in,d.getAddress());}
  if(key==null){msg("No unique matching key. No connection attempted.");return;}
  byte[] bytes=null;if(write){stage="FACE";try(InputStream in=openFace(fu,hkey)){bytes=FaceFile.read(in);}FacePreview.decode(bytes);if(!FaceFile.validate(bytes).equals(expected))throw new IOException("Selected file changed");}
  stage="RFCOMM";msg("Opening secure paired Bluetooth socket...");BluetoothSocket s=d.createRfcommSocketToServiceRecord(SPP);socket=s;timer.schedule(new TimerTask(){public void run(){try{s.close();}catch(Exception ignored){}}},write?600000:35000);s.connect();
  stage="AUTH";try(VelaSession session=new VelaSession(s.getInputStream(),s.getOutputStream())){String region=Locale.getDefault().getCountry();if(region.length()!=2)region="TW";session.auth(key,Build.VERSION.SDK_INT,Build.MODEL,region,this::msg);
  if(!write){stage="LIST";int count=session.list().size();msg("PASS: authenticated encrypted session and watchface list ("+count+" entries). No watchface changed.");}
  else {stage="INSTALL";if(hkey!=null&&session.list().contains(expected)){stage="ACTIVATE";boolean a=session.activate(expected);msg(a?"HISTORY APPLIED":"HISTORY APPLY UNCONFIRMED");return;}boolean success=session.install(bytes,this::msg);if(!success){msg("Transfer acknowledged but new ID not yet in watchface list. Not confirmed.");return;}try{history.saveVerified(bytes,name,System.currentTimeMillis());msg("HISTORY SAVED");}catch(IOException e){msg("HISTORY SAVE FAILED");}}}
 }catch(Exception e){String detail=e.getMessage();if(detail!=null&&detail.matches("[ A-Za-z0-9:;_-]{1,95}"))msg("Stopped at "+stage+": "+detail);else msg("Stopped at "+stage+": "+e.getClass().getSimpleName());}finally{timer.cancel();try{if(socket!=null)socket.close();}catch(Exception ignored){}socket=null;if(key!=null)Arrays.fill(key,(byte)0);runOnUiThread(()->{busy=false;update();});}}).start();}
 @Override protected void onDestroy(){destroyed=true;stopScan("結束");try{if(socket!=null)socket.close();}catch(Exception ignored){}super.onDestroy();}
}



