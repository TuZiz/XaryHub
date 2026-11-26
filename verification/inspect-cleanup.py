from pathlib import Path
import json
R=Path(__file__).resolve().parent.parent
source=(R/'verification/deploy-foila.py').read_text(encoding='utf8')
exec(compile(source[:source.index("plan=remote('inspect')")],str(R/'verification/deploy-foila.py'),'exec'))
now=remote('inspect')
before=json.loads((R/'verification/cloud-before.json').read_text(encoding='utf8'))
print(json.dumps({'before':before,'now':now},ensure_ascii=False,indent=2))
