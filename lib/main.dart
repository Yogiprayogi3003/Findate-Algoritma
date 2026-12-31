import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:share_plus/share_plus.dart';
import 'package:file_picker/file_picker.dart';
import 'package:flutter/services.dart';

void main() => runApp(const FindateApp());

class Food {
  final String id, name, emoji;
  const Food(this.id, this.name, this.emoji);
}
const foods = <Food>[
  Food('carrot', 'Wortel', '🥕'), Food('sausage', 'Sosis', '🌭'),
  Food('burger', 'Burger', '🍔'), Food('chicken', 'Ayam', '🍗'),
  Food('steak', 'Steak', '🥩'), Food('lettuce', 'Selada', '🥬'),
  Food('tomato', 'Tomat', '🍅'), Food('cucumber', 'Timun', '🥒'),
];
class Entry {
  final String id; final int time;
  const Entry(this.id, this.time);
  Map<String,dynamic> toJson()=>{'id':id,'time':time};
  static Entry? fromJson(dynamic v)=>v is Map && foods.any((f)=>f.id==v['id']) && v['time'] is int ? Entry(v['id'] as String,v['time'] as int) : null;
}
class FindateApp extends StatelessWidget {
  const FindateApp({super.key});
  @override Widget build(BuildContext context)=>MaterialApp(
    title:'Findate Algoritma',debugShowCheckedModeBanner:false,
    theme:ThemeData(brightness:Brightness.dark,colorScheme:ColorScheme.fromSeed(seedColor:const Color(0xffa44cff),brightness:Brightness.dark),scaffoldBackgroundColor:const Color(0xff10071f),useMaterial3:true),
    home:const Dashboard());
}
class Dashboard extends StatefulWidget { const Dashboard({super.key}); @override State<Dashboard> createState()=>_DashboardState(); }
class _DashboardState extends State<Dashboard> {
  static const overlayChannel = MethodChannel('id.yogidev.findate_algoritma/overlay');
  static const storageKey='findate-algoritma-v1';
  Future<void> startFloating() async {
    try { final status = await overlayChannel.invokeMethod<String>('startFloating'); if (status == 'permission_required' && mounted) { ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text('Aktifkan izin Tampil di atas aplikasi lain, lalu kembali dan tekan Aktifkan lagi.'))); } }
    on PlatformException catch (e) { if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message ?? 'Tidak dapat menjalankan floating bubble'))); }
  }
  List<Entry> history=[]; bool loading=true;
  @override void initState(){super.initState();load();}
  Future<void> load() async {
    final p=await SharedPreferences.getInstance(); final raw=p.getString(storageKey);
    if(raw!=null){try{history=(jsonDecode(raw) as List).map(Entry.fromJson).whereType<Entry>().toList();}catch(_){history=[];}}
    if(mounted)setState(()=>loading=false);
  }
  Future<void> persist() async {final p=await SharedPreferences.getInstance();await p.setString(storageKey,jsonEncode(history.map((e)=>e.toJson()).toList()));}
  Future<void> add(Food f) async {setState(()=>history.add(Entry(f.id,DateTime.now().millisecondsSinceEpoch)));await persist();}
  Map<String,int> get counts {final c={for(final f in foods)f.id:0};for(final e in history){c[e.id]=(c[e.id]??0)+1;}return c;}
  double pow(double a,int b){var x=1.0;for(var i=0;i<b;i++){x*=a;}return x;}
  List<MapEntry<Food,double>> get candidates {
    if(history.isEmpty)return [];
    final c=counts,recent={for(final f in foods)f.id:0.0},trans={for(final f in foods)f.id:0};
    for(var i=0;i<history.length;i++){recent[history[i].id]=(recent[history[i].id]??0)+pow(.965,history.length-1-i);}
    final last=history.last.id;var total=0;
    for(var i=0;i<history.length-1;i++){if(history[i].id==last){trans[history[i+1].id]=(trans[history[i+1].id]??0)+1;total++;}}
    final mr=recent.values.fold<double>(1,(a,b)=>a>b?a:b),mc=c.values.fold<int>(1,(a,b)=>a>b?a:b),mt=trans.values.fold<int>(1,(a,b)=>a>b?a:b);
    final out=foods.map((f){final freq=c[f.id]!/mc;final tr=total>0?trans[f.id]!/mt:freq;return MapEntry(f,.55*recent[f.id]!/mr+.30*tr+.15*freq);}).toList()..sort((a,b)=>b.value.compareTo(a.value));
    return out.take(3).toList();
  }
  Future<void> exportData() async {await Share.share(jsonEncode({'version':1,'history':history.map((e)=>e.toJson()).toList()}),subject:'Backup Findate Algoritma JSON');}
  Future<void> importData() async {
    final r=await FilePicker.platform.pickFiles(type:FileType.custom,allowedExtensions:['json'],withData:true);if(r==null)return;
    try{final d=jsonDecode(utf8.decode(r.files.single.bytes!));final list=(d is Map?d['history']:d) as List;setState(()=>history=list.map(Entry.fromJson).whereType<Entry>().toList());await persist();}
    catch(_){if(mounted)ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content:Text('File JSON tidak valid')));}
  }
  @override Widget build(BuildContext context){
    final c=counts;
    return Scaffold(
      appBar:AppBar(title:const Text('Findate Algoritma',style:TextStyle(fontWeight:FontWeight.bold)),actions:[IconButton(tooltip:'Aktifkan floating bubble',onPressed:startFloating,icon:const Icon(Icons.bubble_chart)),IconButton(onPressed:exportData,icon:const Icon(Icons.ios_share)),IconButton(onPressed:importData,icon:const Icon(Icons.file_open))]),
      body:loading?const Center(child:CircularProgressIndicator()):ListView(padding:const EdgeInsets.all(14),children:[
        Center(child:Image.asset('assets/findate_logo.png',height:145,fit:BoxFit.contain)),
        Card(color:const Color(0xff321b50),child:ListTile(leading:const Icon(Icons.bubble_chart,color:Color(0xffd8baff)),title:const Text('Floating lintas aplikasi',style:TextStyle(fontWeight:FontWeight.bold)),subtitle:const Text('Tampilkan bubble di atas game Findate'),trailing:FilledButton(onPressed:startFloating,child:const Text('Aktifkan')))),
        Card(color:const Color(0xff25143d),child:Padding(padding:const EdgeInsets.all(14),child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[
          const Text('Catat hasil terbaru',style:TextStyle(fontSize:18,fontWeight:FontWeight.bold)),
          const SizedBox(height:8),const Text('Ketuk makanan yang muncul pada permainan Findate. Hasil langsung tersimpan.'),
          const SizedBox(height:10),
          GridView.builder(shrinkWrap:true,physics:const NeverScrollableScrollPhysics(),itemCount:foods.length,gridDelegate:const SliverGridDelegateWithFixedCrossAxisCount(crossAxisCount:4,childAspectRatio:1.15,crossAxisSpacing:6,mainAxisSpacing:6),itemBuilder:(context,i)=>FilledButton.tonal(onPressed:()=>add(foods[i]),style:FilledButton.styleFrom(padding:const EdgeInsets.all(3)),child:Column(mainAxisAlignment:MainAxisAlignment.center,children:[Text(foods[i].emoji,style:const TextStyle(fontSize:24)),Text(foods[i].name,style:const TextStyle(fontSize:10),maxLines:1,overflow:TextOverflow.ellipsis)]))),
          const SizedBox(height:8),Text('Total hasil: ${history.length} • Makanan muncul: ${c.values.where((v)=>v>0).length}/8'),
        ]))),
        Card(color:const Color(0xff25143d),child:Padding(padding:const EdgeInsets.all(14),child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[
          const Text('🔮 3 kandidat berikutnya',style:TextStyle(fontSize:18,fontWeight:FontWeight.bold)),const SizedBox(height:8),
          if(candidates.isEmpty)const Text('Tambahkan hasil untuk mulai menghitung kandidat.')
          else ...candidates.asMap().entries.map((e)=>ListTile(dense:true,contentPadding:EdgeInsets.zero,leading:Text('${e.key+1}.'),title:Text('${e.value.key.emoji} ${e.value.key.name}'),trailing:Text('${(e.value.value*100).toStringAsFixed(1)}%'))),
          const Text('Estimasi statistik berbobot recency 55%, transisi 30%, dan frekuensi 15%. Bukan prediksi pasti atau akses algoritma internal Findate.',style:TextStyle(fontSize:11,color:Colors.white60)),
        ]))),
        Card(color:const Color(0xff25143d),child:Padding(padding:const EdgeInsets.all(14),child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[
          const Text('Frekuensi makanan',style:TextStyle(fontSize:18,fontWeight:FontWeight.bold)),const SizedBox(height:10),
          GridView.builder(shrinkWrap:true,physics:const NeverScrollableScrollPhysics(),itemCount:foods.length,gridDelegate:const SliverGridDelegateWithFixedCrossAxisCount(crossAxisCount:4,childAspectRatio:1.2),itemBuilder:(context,i)=>Column(children:[Text(foods[i].emoji,style:const TextStyle(fontSize:24)),Text('${c[foods[i].id]}',style:const TextStyle(fontWeight:FontWeight.bold)),Text(foods[i].name,style:const TextStyle(fontSize:10),maxLines:1,overflow:TextOverflow.ellipsis)])),
        ]))),
        Card(color:const Color(0xff25143d),child:Padding(padding:const EdgeInsets.all(14),child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[
          Row(mainAxisAlignment:MainAxisAlignment.spaceBetween,children:[const Text('Riwayat hasil',style:TextStyle(fontSize:18,fontWeight:FontWeight.bold)),IconButton(onPressed:history.isEmpty?null:()async{setState(()=>history.clear());await persist();},icon:const Icon(Icons.delete_forever,color:Colors.redAccent))]),
          if(history.isEmpty)const Text('Belum ada hasil.')
          else ...history.reversed.take(30).map((e){final f=foods.firstWhere((x)=>x.id==e.id);return ListTile(dense:true,contentPadding:EdgeInsets.zero,leading:Text(f.emoji),title:Text(f.name),trailing:IconButton(icon:const Icon(Icons.close),onPressed:()async{setState(()=>history.remove(e));await persist();}));}),
        ]))),
      ]),
    );
  }
}
