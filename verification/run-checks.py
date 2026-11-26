from pathlib import Path
import subprocess,os,zipfile
from xml.etree import ElementTree
R=Path(__file__).resolve().parent.parent
cp=(R/'verification/classpath.txt').read_text(encoding='utf8').strip().split(os.pathsep)
cp=[p for p in cp if not any(name in p for name in ['NextDoorFarm','/Quest/','\\Quest\\'])]
cp.insert(0,str(R/'target/classes'))
cp.append('C:/Users/32633/Desktop/leaf/libraries/org/jetbrains/kotlin/kotlin-stdlib/1.9.25/kotlin-stdlib-1.9.25_r2_153554670.jar')
args=R/'verification/check.args'
args.write_text('\n'.join('"'+s.replace(chr(92),'/')+'"' for s in ['--class-path',os.pathsep.join(cp),str(R/'verification/HubConfigurationCheck.java')]),encoding='utf8')
run=subprocess.run(['java','-Dfile.encoding=UTF-8','-Dstdout.encoding=UTF-8','@'+str(args)],capture_output=True,text=True,encoding='utf8')
print(run.stdout);print(run.stderr)
if run.returncode:raise SystemExit(run.returncode)
version=ElementTree.parse(R/'pom.xml').getroot().find('{*}version').text
jar=R/f'target/XaryHub-{version}.jar'
with zipfile.ZipFile(jar) as z:
 assert not z.testzip()
 forbidden=[n for n in z.namelist() if n.startswith(('hubs/','xerr-assets/','xerr-layout/','org/bukkit/','io/papermc/')) or n.endswith(('.png','.ttf')) or n=='config.yml']
 assert not forbidden,forbidden
 assert 'ym/xaryhub/config/AssetInstaller.class' not in z.namelist()
 text=z.read('plugin.yml').decode('utf8')
 assert "folia-supported: true" in text and '  - Xerr' in text
 assert text.split('softdepend:')[0].find('NextDoorFarm')<0
 print('PASS final JAR content, descriptor, no assets/configs/server APIs. Bytes:',jar.stat().st_size)
