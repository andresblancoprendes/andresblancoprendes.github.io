"""Download official public prices, retaining the last good copy on any failure."""
import gzip, json, math, urllib.request, pathlib, datetime
ROOT=pathlib.Path(__file__).resolve().parents[1]/'data'
ES='https://energia.serviciosmin.gob.es/ServiciosRESTCarburantes/PreciosCarburantes/'
PT='https://precoscombustiveis.dgeg.gov.pt/api/PrecoComb/PesquisarPostos?'
def get(url):
    req=urllib.request.Request(url,headers={'Accept':'application/json','User-Agent':'BlancoLab-Gasolina-Web/1.0'})
    with urllib.request.urlopen(req,timeout=40) as response:
        return json.load(response)
def n(x):
    try:return float(str(x).replace(',','.'))
    except (ValueError,TypeError):return float('nan')
def valid(r):
    a,b,p=r[3:6]
    return all(map(math.isfinite,(a,b,p))) and abs(a)<=90 and abs(b)<=180 and (a or b) and 0<p<20
def es(diesel):
    j=get(ES+'EstacionesTerrestres/FiltroProducto/'+str(4 if diesel else 1))
    return [[x.get('IDEESS'),x.get('Rótulo'),str(x.get('Dirección',''))+', '+str(x.get('Localidad','')),n(x.get('Latitud')),n(x.get('Longitud (WGS84)')),n(x.get('Precio Gasoleo A' if diesel else 'Precio Gasolina 95 E5') or x.get('PrecioProducto')),j.get('Fecha','')] for x in j['ListaEESSPrecio'] if x.get('Tipo Venta')=='P']
def pt(diesel):
    j=get(PT+'idsTiposComb='+str(2101 if diesel else 3201)+'&qtdPorPagina=5000&pagina=1&orderDesc=0')
    rows=j['resultado']
    if not j.get('status') or not rows or int(rows[0].get('Quantidade',len(rows)))>len(rows):raise ValueError('Respuesta incompleta')
    return [[x.get('Id'),x.get('Nome'),str(x.get('Morada',''))+', '+str(x.get('Localidade','')),n(x.get('Latitude')),n(x.get('Longitude')),n(x.get('Preco')),x.get('DataAtualizacao','')] for x in rows if x.get('Combustivel')==('Gasóleo simples' if diesel else 'Gasolina simples 95')]
metadata=ROOT/'updated.json'
try: dates=json.loads(metadata.read_text())
except Exception:dates={}
for country,func in [('es',es),('pt',pt)]:
    for fuel in ('gas','diesel'):
        name=country+'_'+fuel
        try:
            rows=[r for r in func(fuel=='diesel') if valid(r)]
            if len(rows)<1000:raise ValueError('Respuesta parcial')
            (ROOT/(name+'.json.gz')).write_bytes(gzip.compress(json.dumps(rows,ensure_ascii=False,separators=(',',':'),allow_nan=False).encode(),mtime=0))
            dates[name]=datetime.datetime.now(datetime.timezone.utc).isoformat()
            print(name,len(rows))
        except Exception as e: print(name,'se conserva copia anterior:',str(e))
metadata.write_text(json.dumps(dates,indent=2)+'\n')
