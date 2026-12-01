from pathlib import Path

page = Path("app-src/app/page.tsx")
source = page.read_text(encoding="utf-8")

def replace_once(old: str, new: str, label: str):
    global source
    count = source.count(old)
    if count != 1:
        raise SystemExit(f"Expected exactly one match for {label}, found {count}")
    source = source.replace(old, new, 1)

replace_once(
"  const fileRef=useRef<HTMLInputElement>(null)\n",
"  const fileRef=useRef<HTMLInputElement>(null)\n  function nativeWidget(){return (window as any).Capacitor?.Plugins?.ScheduleWidget}\n",
"native bridge"
)

replace_once(
"  useEffect(()=>{ if(loaded) localStorage.setItem('uroki-schedule-v1',JSON.stringify(schedule)) },[schedule,loaded])\n",
"  useEffect(()=>{ if(loaded) { localStorage.setItem('uroki-schedule-v1',JSON.stringify(schedule)); nativeWidget()?.saveSchedule({json:JSON.stringify({schedule})}).catch(()=>{}) } },[schedule,loaded])\n",
"schedule persistence and widget sync"
)

replace_once(
"  function exportJson(){const blob=new Blob([JSON.stringify({schedule},null,2)],{type:'application/json'});const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download='uroki-schedule.json';a.click();URL.revokeObjectURL(url)}\n",
"  async function exportJson(){const json=JSON.stringify({schedule},null,2);const native=nativeWidget();if(native?.exportJson){try{const result=await native.exportJson({json});if(!result?.cancelled)setNotice('Резервная копия JSON сохранена.');}catch{setNotice('Не удалось сохранить JSON. Попробуй ещё раз.')}return}const blob=new Blob([json],{type:'application/json'});const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download='uroki-schedule.json';document.body.appendChild(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(url),1500)}\n",
"JSON export"
)

replace_once(
"Данные хранятся на этом устройстве в браузере.",
"Расписание хранится на этом устройстве. Чтобы добавить виджет, удерживай пустое место рабочего стола, открой «Виджеты» и выбери «Уроки».",
"widget instructions"
)




replace_once(
"const palette = ['#7c6cf2','#e58b45','#36a58a','#d66b91','#4f91d5','#b18a43','#7e8795','#a16bd1','#d16a55','#559b72']\n",
"const palette = ['#7c6cf2','#e58b45','#36a58a','#d66b91','#4f91d5','#b18a43','#7e8795','#a16bd1','#d16a55','#559b72']\nconst subjectPresets = [{name:'Алгебра',color:'#e85b45'},{name:'Геометрия',color:'#d97745'},{name:'Русский язык',color:'#9b70df'},{name:'Литература',color:'#b16bd1'},{name:'Английский язык',color:'#4f91d5'},{name:'История',color:'#b18a43'},{name:'Обществознание',color:'#c18a48'},{name:'География',color:'#36a58a'},{name:'Биология',color:'#559b72'},{name:'Химия',color:'#25a58a'},{name:'Физика',color:'#4f91d5'},{name:'Информатика',color:'#5577d5'},{name:'Физкультура',color:'#d66b55'},{name:'Музыка',color:'#d66b91'},{name:'ИЗО',color:'#a16bd1'},{name:'Технология',color:'#7e8795'},{name:'Разговоры о важном',color:'#7c6cf2'}]\nfunction subjectDefaultColor(subject:string){const s=subject.toLocaleLowerCase('ru').replace(/ё/g,'е');const preset=subjectPresets.find(p=>p.name.toLocaleLowerCase('ru')===s);if(preset)return preset.color;let hash=0;for(let i=0;i<s.length;i++)hash=(hash*31+s.charCodeAt(i))|0;return 'hsl('+(Math.abs(hash)%360)+' 62% 55%)'}\n",
"subject catalog and stable subject color"
)
replace_once(
"  const [subject,setSubject]=useState(''); const [room,setRoom]=useState(''); const [start,setStart]=useState('08:30'); const [end,setEnd]=useState('09:10'); const [color,setColor]=useState(palette[0])\n",
"  const [subject,setSubject]=useState(''); const [room,setRoom]=useState(''); const [start,setStart]=useState('08:30'); const [end,setEnd]=useState('09:10'); const [color,setColor]=useState(palette[0]); const [subjectColors,setSubjectColors]=useState<Record<string,string>>({})\n",
"subject color state"
)
replace_once(
"  useEffect(()=>{ try { const saved=localStorage.getItem('uroki-schedule-v1'); if(saved) setSchedule(JSON.parse(saved)) } catch{} setLoaded(true); if('serviceWorker' in navigator) navigator.serviceWorker.register('/sw.js').catch(()=>{}) },[])\n",
"  useEffect(()=>{ try { const savedColors=JSON.parse(localStorage.getItem('uroki-subject-colors-v1')||'{}'); setSubjectColors(savedColors); const saved=localStorage.getItem('uroki-schedule-v1'); if(saved){const data=JSON.parse(saved);setSchedule(Object.fromEntries(days.map(d=>[d,(data[d]||[]).map((l:any)=>({...l,color:savedColors[l.subject]||l.color||subjectDefaultColor(l.subject)}))])))} } catch{} setLoaded(true); if('serviceWorker' in navigator) navigator.serviceWorker.register('/sw.js').catch(()=>{}) },[])\n",
"load schedule and subject colors"
)
replace_once(
"  useEffect(()=>{ if(loaded) { localStorage.setItem('uroki-schedule-v1',JSON.stringify(schedule)); nativeWidget()?.saveSchedule({json:JSON.stringify({schedule})}).catch(()=>{}) } },[schedule,loaded])\n",
"  useEffect(()=>{ if(loaded) { localStorage.setItem('uroki-schedule-v1',JSON.stringify(schedule)); localStorage.setItem('uroki-subject-colors-v1',JSON.stringify(subjectColors)); nativeWidget()?.saveSchedule({json:JSON.stringify({schedule})}).catch(()=>{}) } },[schedule,subjectColors,loaded])\n",
"persist schedule and subject colors"
)
replace_once(
"  function openAdd(){setEditing(null);setSubject('');setRoom('');setStart('08:30');setEnd('09:10');setColor(palette[0]);setModal(true)}\n",
"  function openAdd(){setEditing(null);setSubject('');setRoom('');setStart('08:30');setEnd('09:10');setColor(palette[0]);setModal(true)}\n  function chooseSubject(name:string,defaultColor:string){setSubject(name);setColor(subjectColors[name]||defaultColor)}\n",
"subject selection handler"
)
replace_once(
"  function saveLesson(){ if(!subject.trim()) return; const item={id:editing?.id||uid(),subject:subject.trim(),room:room.trim(),start,end,color}; setSchedule(s=>({...s,[day]:editing?s[day].map(x=>x.id===editing.id?item:x):[...s[day],item]}));setModal(false) }\n",
"  function saveLesson(){ if(!subject.trim()) return; const name=subject.trim(); const chosenColor=color||subjectColors[name]||subjectDefaultColor(name); const item={id:editing?.id||uid(),subject:name,room:room.trim(),start,end,color:chosenColor}; setSubjectColors(s=>({...s,[name]:chosenColor})); setSchedule(s=>Object.fromEntries(days.map(d=>[d,(s[d]||[]).map(x=>x.subject===name?{...x,color:chosenColor}:x)]).concat([[day,editing?(s[day]||[]).map(x=>x.id===editing.id?item:x):[...(s[day]||[]),item]])));setModal(false) }\n",
"save lesson and apply color to all same-subject lessons"
)
replace_once(
"      color: palette[lessonIndex % palette.length]\n",
"      color: subjectDefaultColor(subject)\n",
"Eljur import subject color"
)
replace_once(
"return [{id:uid(),subject,room:roomMatch?.[1]||'',start,end,color:palette[index%palette.length]}]",
"return [{id:uid(),subject,room:roomMatch?.[1]||'',start,end,color:subjectDefaultColor(subject)}]",
"table import subject color"
)
replace_once(
"color:x.color||palette[i%palette.length]",
"color:x.color||subjectDefaultColor(String(x.subject||x.title||x.name||'Урок'))",
"JSON import subject color"
)
replace_once(
"<label>Название предмета<input value={subject} onChange={e=>setSubject(e.target.value)} placeholder=\"Например, Математика\" autoFocus/></label>",
"<label>Предмет</label><div className=\"subject-catalog\">{subjectPresets.map(p=><button type=\"button\" key={p.name} className=\"small-btn\" onClick={()=>chooseSubject(p.name,p.color)} style={{borderColor:subject===p.name?(subjectColors[p.name]||p.color):undefined,background:subject===p.name?(subjectColors[p.name]||p.color)+'30':undefined}}><span style={{display:'inline-block',width:9,height:9,borderRadius:20,background:subjectColors[p.name]||p.color}}/>{p.name}</button>)}</div><label>Свой предмет<input value={subject} onChange={e=>{setSubject(e.target.value);setColor(subjectColors[e.target.value]||subjectDefaultColor(e.target.value))}} placeholder=\"Введи название своего предмета\" autoFocus/></label>",
"catalog in add lesson dialog"
)
replace_once(
".palette{",
".subject-catalog{display:flex;flex-wrap:wrap;gap:7px;margin:8px 0 14px}.subject-catalog .small-btn{padding:7px 9px;font-size:12px}.palette{",
"catalog styling"
)
page.write_text(source, encoding="utf-8")
print("Patched app: subject catalog, stable subject colors, custom color persistence and same-subject color propagation.")
