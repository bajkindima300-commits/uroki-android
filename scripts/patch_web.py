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
"  const fileRef=useRef<HTMLInputElement>(null)\n  const photoRef=useRef<HTMLInputElement>(null)\n  function nativeWidget(){return (window as any).Capacitor?.Plugins?.ScheduleWidget}\n",
"refs and native bridge"
)

replace_once(
"  useEffect(()=>{ if(loaded) localStorage.setItem('uroki-schedule-v1',JSON.stringify(schedule)) },[schedule,loaded])\n",
"  useEffect(()=>{ if(loaded) { localStorage.setItem('uroki-schedule-v1',JSON.stringify(schedule)); nativeWidget()?.saveSchedule({json:JSON.stringify({schedule})}).catch(()=>{}) } },[schedule,loaded])\n",
"schedule persistence and widget sync"
)

replace_once(
"  function exportJson(){const blob=new Blob([JSON.stringify({schedule},null,2)],{type:'application/json'});const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download='uroki-schedule.json';a.click();URL.revokeObjectURL(url)}\n",
"  async function exportJson(){const json=JSON.stringify({schedule},null,2);const native=nativeWidget();if(native?.exportJson){try{const result=await native.exportJson({json});if(!result?.cancelled)setNotice('Резервная копия JSON сохранена.');}catch{setNotice('Не удалось сохранить JSON. Попробуй ещё раз.')}return}const blob=new Blob([json],{type:'application/json'});const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download='uroki-schedule.json';document.body.appendChild(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(url),1500)}\n  function photoChosen(e:React.ChangeEvent<HTMLInputElement>){const file=e.target.files?.[0];if(!file)return;const reader=new FileReader();reader.onload=()=>{const image=new Image();image.onload=async()=>{const scale=Math.min(1,1200/Math.max(image.width,image.height));const canvas=document.createElement('canvas');canvas.width=Math.max(1,Math.round(image.width*scale));canvas.height=Math.max(1,Math.round(image.height*scale));const ctx=canvas.getContext('2d');if(!ctx){setNotice('Не удалось обработать фотографию.');return}ctx.drawImage(image,0,0,canvas.width,canvas.height);const dataUrl=canvas.toDataURL('image/jpeg',0.78);try{localStorage.setItem('uroki-widget-photo-v1',dataUrl);const native=nativeWidget();if(native?.setPhoto)await native.setPhoto({dataUrl});setNotice('Фотография виджета сохранена. Добавь виджет «Уроки» на главный экран.')}catch{setNotice('Не удалось сохранить фотографию виджета. Выбери изображение поменьше.')}};image.onerror=()=>setNotice('Не удалось открыть выбранную фотографию.');image.src=String(reader.result||'')};reader.readAsDataURL(file);e.target.value=''}\n",
"JSON export and photo picker"
)

replace_once(
"     {settingsOpen&&<div className=\"settings-panel\"><b>Настройки расписания</b><p>Данные хранятся на этом устройстве в браузере.</p><div className=\"setting-row\"><span>Экспортировать резервную копию</span><button className=\"small-btn\" onClick={exportJson}>Экспорт JSON</button></div><div className=\"setting-row\"><span>Очистить расписание</span><button className=\"small-btn danger\" onClick={reset}>Сбросить</button></div></div>}\n",
"     {settingsOpen&&<div className=\"settings-panel\"><b>Настройки расписания</b><p>Расписание хранится на этом устройстве. Для Android-виджета выбери фотографию.</p><div className=\"setting-row\"><span>Фотография виджета</span><button className=\"small-btn\" onClick={()=>photoRef.current?.click()}>Выбрать фото</button><input ref={photoRef} type=\"file\" accept=\"image/*\" hidden onChange={photoChosen}/></div><div className=\"setting-row\"><span>Экспортировать резервную копию</span><button className=\"small-btn\" onClick={exportJson}>Экспорт JSON</button></div><div className=\"setting-row\"><span>Очистить расписание</span><button className=\"small-btn danger\" onClick={reset}>Сбросить</button></div></div>}\n",
"widget photo setting"
)

page.write_text(source, encoding="utf-8")
print("Patched app page: native widget sync, photo selection, Android JSON export.")
