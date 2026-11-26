"""Deploy only the two requested JARs and clear Xerr display resources with recoverable backups."""
from pathlib import Path
import base64,gzip,hashlib,importlib.util,json,subprocess,uuid,zipfile,shutil,sys
R=Path(__file__).resolve().parent.parent
LOCAL=Path('C:/Users/32633/Desktop/foila')
RUN='xaryhub-empty-'+uuid.uuid4().hex
spec=importlib.util.spec_from_file_location('foila_deploy',LOCAL/'tools/cloud/deploy_plugin.py')
deploy=importlib.util.module_from_spec(spec);spec.loader.exec_module(deploy)
xerr=Path('C:/Users/32633/Desktop/leaf/plugins/Xerr-2.3.0.jar')
hub=R/'target/XaryHub-1.5.0.jar'
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
base="""schema-version: 1
# 保留原始Xerr JAR；停用所有默认显示，不分发Xerr资源包。
feature:
  gui:
    enable: false
    start: '<<'
    end: '>>'
  tab:
    enable: false
    start: '<<'
    end: '>>'
    refresh: 10
    hide-background: false
  tooltip:
    enable: false
    start: '<<tooltip:'
    end: '>>'
  actionbar:
    enable: false
  hide:
    hud:
      heart: false
      food: false
      oxygen: false
      armor: false
  version:
    cross-version: true
    version-id: 260300
resource-pack:
  compression: true
  protection: false
  self-host:
    enabled: false
    bind-address: '0.0.0.0'
    port: 8163
    public-url: ''
    send-on-join: false
    force: false
"""
files={
 'config.yml':base,
 'core/display/stack/settings.yml':"schema-version: 1\n# 空载安装：不显示默认堆叠通知。\nenabled: false\n",
 'core/display/external-bossbars.yml':"schema-version: 1\n# 空载安装：不接管原版BossBar。\nenabled: false\n"
}
with zipfile.ZipFile(xerr) as z:
 directories=sorted(set(n.rstrip('/') for n in z.namelist() if n.startswith('core/') and n.endswith('/'))|{'core/assets/skin','core/assets/hotbar','core/pack-overrides','core/assets/image/xerr_background'})
root_before={}
worker=r"""
$ErrorActionPreference='Stop'
$req=[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($requestBase64))|ConvertFrom-Json
$root='D:\Foila-server\Foila-生存服'
$plugins=Join-Path $root 'plugins'
if($req.id -notmatch '^xaryhub-empty-[a-f0-9]{32}$'){throw 'Invalid identity'}
$backup=Join-Path 'D:\Foila-server\.deploy-backups-survival' $req.id
function Sha([string]$p){return (Get-FileHash -LiteralPath $p -Algorithm SHA256).Hash.ToLowerInvariant()}
function Checked([string]$name){
 if($name -notin @('Xerr','XaryHub')){throw 'Unexpected plugin folder'}
 $target=[IO.Path]::GetFullPath((Join-Path $plugins $name))
 if(-not $target.StartsWith($plugins+'\',[StringComparison]::OrdinalIgnoreCase) -or [IO.Path]::GetFileName($target) -ne $name){throw 'Folder outside approved plugin path'}
 if(Test-Path -LiteralPath $target){
  $nodes=@(Get-Item -LiteralPath $target)+@(Get-ChildItem -LiteralPath $target -Force -Recurse)
  foreach($node in $nodes){if($node.Attributes -band [IO.FileAttributes]::ReparsePoint){throw "Linked path not supported: $($node.FullName)"}}
 }
 return $target
}
function State {
 $state=@{}
 foreach($name in @('Xerr','XaryHub')){
  $target=Checked $name
  $rows=@()
  if(Test-Path -LiteralPath $target){
   foreach($f in Get-ChildItem -LiteralPath $target -Recurse -File -Force){
    $rows+=@{path=$f.FullName.Substring($target.Length+1).Replace('\','/');sha256=(Sha $f.FullName)}
   }
  }
  $state[$name]=@{exists=(Test-Path -LiteralPath $target);files=$rows}
 }
 return $state
}
if($req.mode -eq 'inspect'){
 $result=@{state=(State)}
}elseif($req.mode -eq 'apply'){
 $current=State
 foreach($name in @('Xerr','XaryHub')){
  $before=$req.before.$name
  $now=$current[$name]
  $old=@($before.files|ForEach-Object {$_.path+':'+$_.sha256}|Sort-Object)
  $new=@($now.files|ForEach-Object {$_.path+':'+$_.sha256}|Sort-Object)
  if($before.exists -ne $now.exists -or ($old -join '|') -ne ($new -join '|')){throw ("Concurrent change in $name; no folders moved; exists="+$before.exists+":"+$now.exists+" old="+($old -join '|')+" new="+($new -join '|'))}
 }
 if(Test-Path -LiteralPath $backup){throw 'Backup already exists'}
 New-Item -ItemType Directory -Path $backup|Out-Null
 foreach($name in @('Xerr','XaryHub')){
  $target=Checked $name
  $destination=[IO.Path]::GetFullPath((Join-Path $backup $name))
  if(-not $destination.StartsWith($backup+'\',[StringComparison]::OrdinalIgnoreCase)){throw 'Backup outside approved directory'}
  if(Test-Path -LiteralPath $target){Move-Item -LiteralPath $target -Destination $destination}
 }
 $xerr=Checked 'Xerr'
 foreach($dir in $req.directories){
  if($dir -notmatch '^core(/[a-zA-Z0-9_./-]+)?$' -or $dir.Contains('..')){throw 'Invalid guard directory'}
  [IO.Directory]::CreateDirectory((Join-Path $xerr $dir))|Out-Null
 }
 foreach($f in $req.files){
  if($f.path -notin @('config.yml','core/display/stack/settings.yml','core/display/external-bossbars.yml')){throw 'Unexpected infrastructure file'}
  $p=Join-Path $xerr $f.path
  [IO.Directory]::CreateDirectory((Split-Path -Parent $p))|Out-Null
  [IO.File]::WriteAllText($p,$f.content,[Text.UTF8Encoding]::new($false))
 }
 $after=State
 $result=@{state=$after;backup=$backup}
 $result|ConvertTo-Json -Depth 8|Set-Content -LiteralPath (Join-Path $backup 'cleanup-report.json') -Encoding UTF8
}else{throw 'Unknown mode'}
'EMPTY_RESULT:'+($result|ConvertTo-Json -Depth 8 -Compress)
"""
def remote(mode,**payload):
 req={'id':RUN,'mode':mode,**payload}
 script="$requestBase64='"+base64.b64encode(json.dumps(req).encode()).decode()+"'\n"+worker
 boot="$ErrorActionPreference='Stop';[Console]::OutputEncoding=[Text.UTF8Encoding]::new($false);$b=[Convert]::FromBase64String([Console]::In.ReadLine());$m=[IO.MemoryStream]::new($b);$g=[IO.Compression.GZipStream]::new($m,[IO.Compression.CompressionMode]::Decompress);$r=[IO.StreamReader]::new($g,[Text.Encoding]::UTF8);try{$s=$r.ReadToEnd()}finally{$r.Dispose();$m.Dispose()};& ([ScriptBlock]::Create($s))"
 run=subprocess.run(['ssh','-p','2022',*deploy.OPTIONS,deploy.HOST,'powershell.exe','-NoLogo','-NoProfile','-NonInteractive','-EncodedCommand',base64.b64encode(boot.encode('utf-16le')).decode()],input=base64.b64encode(gzip.compress(script.encode()))+b'\n',capture_output=True,timeout=90)
 if run.returncode:raise RuntimeError((run.stderr+run.stdout).decode('utf8',errors='replace'))
 for line in run.stdout.decode('utf-8-sig').splitlines():
  if line.startswith('EMPTY_RESULT:'):return json.loads(line[len('EMPTY_RESULT:'):])
 raise RuntimeError('Missing remote cleanup result')
plan=remote('inspect')
(R/'verification/cloud-before.json').write_text(json.dumps(plan,ensure_ascii=False,indent=2),encoding='utf8')
backup=(LOCAL/'.codex-backups'/RUN).resolve()
assert backup.is_relative_to(LOCAL.resolve())
backup.mkdir(parents=True,exist_ok=False)
local_before={}
for name in ['Xerr','XaryHub']:
 target=(LOCAL/'plugins'/name).resolve()
 assert target.parent==(LOCAL/'plugins').resolve() and target.name==name
 if target.exists():
  for p in [target,*target.rglob('*')]:
   if p.is_symlink() or p.is_junction():raise RuntimeError('Linked local resource directory: '+str(p))
  local_before[name]=[{'path':p.relative_to(target).as_posix(),'sha256':sha(p)}for p in target.rglob('*')if p.is_file()]
  destination=(backup/name).resolve();assert destination.is_relative_to(backup)
  target.rename(destination)
 else:local_before[name]=[]
for directory in directories:(LOCAL/'plugins/Xerr'/directory).mkdir(parents=True,exist_ok=True)
for rel,content in files.items():
 p=LOCAL/'plugins/Xerr'/rel;p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(content.encode('utf8'))
after=remote('apply',before=plan['state'],directories=directories,files=[{'path':p,'content':content}for p,content in files.items()])
local_after=[{'path':p.relative_to(LOCAL/'plugins/Xerr').as_posix(),'sha256':sha(p)}for p in (LOCAL/'plugins/Xerr').rglob('*')if p.is_file()]
assert len(local_after)==len(files)
assert not (LOCAL/'plugins/XaryHub').exists()
expected={rel:hashlib.sha256(content.encode()).hexdigest()for rel,content in files.items()}
assert {f['path']:f['sha256']for f in local_after}==expected
assert {f['path']:f['sha256']for f in after['state']['Xerr']['files']}==expected
assert not after['state']['XaryHub']['exists']
jars=[]
for src in [xerr,hub]:
 info=deploy.inspect_jar(src)
 matches=[]
 for p in (LOCAL/'plugins').glob('*.jar'):
  try:
   if deploy.inspect_jar(p)['name'].casefold()==info['name'].casefold():matches.append(p)
  except (ValueError,zipfile.BadZipFile):pass
 if len(matches)>1:raise RuntimeError('Duplicate '+info['name'])
 target=matches[0] if matches else LOCAL/'plugins'/(info['name']+'.jar')
 if target.exists() and sha(target)!=info['sha256']:target=LOCAL/'plugins/update'/target.name
 if not target.exists() or sha(target)!=info['sha256']:
  if target.exists():shutil.copy2(target,backup/('previous-'+target.name))
  target.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(src,target)
 assert sha(target)==info['sha256']
 run=subprocess.run([sys.executable,'-X','utf8',str(LOCAL/'tools/cloud/deploy_plugin.py'),'--jar',str(src)],check=True,capture_output=True,text=True,encoding='utf8')
 result=json.loads(run.stdout)
 jars.append({'name':info['name'],'version':info['version'],'sha256':info['sha256'],'local_target':str(target),'cloud':result})
prior=[p for p in (LOCAL/'.codex-backups').glob('xaryhub-empty-*') if p!=backup]
report={'id':RUN,'local_backup':str(backup),'cloud_backup':after['backup'],'earlier_cleanup_backups':[{'local':str(p),'cloud':'D:/Foila-server/.deploy-backups-survival/'+p.name}for p in prior],'jars':jars,'local_removed_files':sum(map(len,local_before.values())),'cloud_removed_files':sum(len(x['files'])for x in plan['state'].values()),'remaining_Xerr_files':local_after,'empty_guard_directories':directories,'hub_configuration_installed':False,'restart_performed':False,'runtime_verified':False}
(R/'verification/deployment-report.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf8')
(backup/'deployment-report.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf8')
print(json.dumps(report,ensure_ascii=False,indent=2))
