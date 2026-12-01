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
