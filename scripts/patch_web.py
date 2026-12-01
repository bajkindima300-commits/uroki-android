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

page.write_text(source, encoding="utf-8")
print("Patched app page: native widget sync, Android JSON export and widget instructions.")


# Subject templates: one tap fills the subject name and its default color.
replace_once(
"const palette = ['#7c6cf2','#e58b45','#36a58a','#d66b91','#4f91d5','#b18a43','#7e8795','#a16bd1','#d16a55','#559b72']\n",
"const palette = ['#7c6cf2','#e58b45','#36a58a','#d66b91','#4f91d5','#b18a43','#7e8795','#a16bd1','#d16a55','#559b72']\nconst subjectPresets = [{name:'Алгебра',color:'#e85b45'},{name:'Геометрия',color:'#d97745'},{name:'Русский язык',color:'#9b70df'},{name:'Литература',color:'#b16bd1'},{name:'Английский язык',color:'#4f91d5'},{name:'История',color:'#b18a43'},{name:'Обществознание',color:'#c18a48'},{name:'География',color:'#36a58a'},{name:'Биология',color:'#559b72'},{name:'Химия',color:'#25a58a'},{name:'Физика',color:'#4f91d5'},{name:'Информатика',color:'#5577d5'},{name:'Физкультура',color:'#d66b55'},{name:'Музыка',color:'#d66b91'},{name:'ИЗО',color:'#a16bd1'},{name:'Технология',color:'#7e8795'},{name:'Разговоры о важном',color:'#7c6cf2'}]\n",
"subject preset catalog"
)

replace_once(
"  const [subject,setSubject]=useState(''); const [room,setRoom]=useState(''); const [start,setStart]=useState('08:30'); const [end,setEnd]=useState('09:10'); const [color,setColor]=useState(palette[0])\n",
"  const [subject,setSubject]=useState(''); const [room,setRoom]=useState(''); const [start,setStart]=useState('08:30'); const [end,setEnd]=useState('09:10'); const [color,setColor]=useState(palette[0]); const [subjectColors,setSubjectColors]=useState<Record<string,string>>({})\n",
"subject color state"
)

replace_once(
"  useEffect(()=>{ try { const saved=localStorage.getItem('uroki-schedule-v1'); if(saved) setSchedule(JSON.parse(saved)) } catch{} setLoaded(true); if('serviceWorker' in navigator) navigator.serviceWorker.register('/sw.js').catch(()=>{}) },[])\n",
"  useEffect(()=>{ try { const saved=localStorage.getItem('uroki-schedule-v1'); if(saved) setSchedule(JSON.parse(saved)); const colors=localStorage.getItem('uroki-subject-colors-v1'); if(colors) setSubjectColors(JSON.parse(colors)) } catch{} setLoaded(true); if('serviceWorker' in navigator) navigator.serviceWorker.register('/sw.js').catch(()=>{}) },[])\n",
"load saved subject colors"
)

replace_once(
"  useEffect(()=>{ if(loaded) { localStorage.setItem('uroki-schedule-v1',JSON.stringify(schedule)); nativeWidget()?.saveSchedule({json:JSON.stringify({schedule})}).catch(()=>{}) } },[schedule,loaded])\n",
"  useEffect(()=>{ if(loaded) { localStorage.setItem('uroki-schedule-v1',JSON.stringify(schedule)); localStorage.setItem('uroki-subject-colors-v1',JSON.stringify(subjectColors)); nativeWidget()?.saveSchedule({json:JSON.stringify({schedule})}).catch(()=>{}) } },[schedule,subjectColors,loaded])\n",
"persist subject colors"
)

replace_once(
"  function openAdd(){setEditing(null);setSubject('');setRoom('');setStart('08:30');setEnd('09:10');setColor(palette[0]);setModal(true)}\n",
"  function openAdd(){setEditing(null);setSubject('');setRoom('');setStart('08:30');setEnd('09:10');setColor(palette[0]);setModal(true)}\n  function chooseSubject(name:string,defaultColor:string){setSubject(name);setColor(subjectColors[name]||defaultColor)}\n",
"subject preset selection"
)

replace_once(
"  function saveLesson(){ if(!subject.trim()) return; const item={id:editing?.id||uid(),subject:subject.trim(),room:room.trim(),start,end,color}; setSchedule(s=>({...s,[day]:editing?s[day].map(x=>x.id===editing.id?item:x):[...s[day],item]}));setModal(false) }\n",
"  function saveLesson(){ if(!subject.trim()) return; const name=subject.trim(); const item={id:editing?.id||uid(),subject:name,room:room.trim(),start,end,color}; setSubjectColors(s=>({...s,[name]:color})); setSchedule(s=>({...s,[day]:editing?s[day].map(x=>x.id===editing.id?item:x):[...s[day],item]}));setModal(false) }\n",
"remember custom subject color"
)

replace_once(
"<label>Название предмета<input value={subject} onChange={e=>setSubject(e.target.value)} placeholder=\"Например, Математика\" autoFocus/></label>",
"<label>Предмет</label><div style={{display:'flex',flexWrap:'wrap',gap:6,marginBottom:12}}>{subjectPresets.map(p=><button type=\"button\" key={p.name} className=\"small-btn\" onClick={()=>chooseSubject(p.name,p.color)} style={{borderColor:subject===p.name?p.color:undefined,background:subject===p.name?p.color+'30':undefined}}><span style={{width:8,height:8,borderRadius:20,background:subjectColors[p.name]||p.color,display:'inline-block'}}/>{p.name}</button>)}</div><label>Свой предмет<input value={subject} onChange={e=>{setSubject(e.target.value);if(subjectColors[e.target.value])setColor(subjectColors[e.target.value])}} placeholder=\"Введи название своего предмета\" autoFocus/></label>",
"preset picker and custom subject input"
)
