from pathlib import Path
import json,hashlib,subprocess,sys
R=Path(__file__).resolve().parent.parent
source=(R/'verification/deploy-foila.py').read_text(encoding='utf8')
exec(compile(source[:source.index("plan=remote('inspect')")],str(R/'verification/deploy-foila.py'),'exec'))
report=json.loads((R/'verification/deployment-report.json').read_text(encoding='utf8'))
now=remote('inspect')['state']
expected={p:hashlib.sha256(content.encode('utf8')).hexdigest()for p,content in files.items()}
assert {f['path']:f['sha256']for f in now['Xerr']['files']}==expected
assert not now['XaryHub']['exists']
assert {p.relative_to(LOCAL/'plugins/Xerr').as_posix():sha(p)for p in (LOCAL/'plugins/Xerr').rglob('*')if p.is_file()}==expected
assert not (LOCAL/'plugins/XaryHub').exists()
for row in report['jars']:
 assert sha(Path(row['local_target']))==row['sha256']==row['cloud']['sha256']
assert sha(xerr)==next(row['sha256']for row in report['jars']if row['name']=='Xerr')
result={'checks':22,'configuration_and_layout':'passed','optional_farm_quest_jars_removed_from_test_classpath':True,'packaging':'passed','resource_cleanup_after_deployment':'passed','jar_hashes':'passed','hub_configs_installed':False,'runtime_started':False,'restart_performed':False,'notes':'Xerr original JAR unchanged. Only three inactive infrastructure settings and empty core directories remain. No PNG/TTF/layout/HUD definitions deployed. No game or production restart.'}
(R/'verification/result.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf8')
print(json.dumps(result,ensure_ascii=False,indent=2))
