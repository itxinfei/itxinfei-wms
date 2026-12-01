import{d as $,c,n as x,j as v,k as w,z as k,q as b,f as d,F as z,B as A,A as _,_ as S}from"./index-b1Y0DOrl.js";const C={class:"stage-bar"},j={key:0,class:"stage-canceled"},B={key:1,class:"stage-next"},D=$({__name:"index",props:{stages:{},activeIndex:{},canceled:{type:Boolean},nextAction:{}},setup(t){function e(o,r){return o.time?String(o.time).replace("T"," ").slice(0,16):r<=0?"已创建":"待开始"}return(o,r)=>{const s=b("el-step"),n=b("el-steps");return d(),c("div",C,[t.canceled?(d(),c("div",j,"当前单据已取消")):x("",!0),v(n,{active:t.canceled?0:t.activeIndex+1,"finish-status":"success","align-center":""},{default:w(()=>[(d(!0),c(z,null,A(t.stages,(p,l)=>(d(),_(s,{key:`${l}-${p.label}`,title:p.label,description:e(p,l)},null,8,["title","description"]))),128))]),_:1},8,["active"]),t.nextAction?(d(),c("p",B,"下一步："+k(t.nextAction),1)):x("",!0)])}}}),I=S(D,[["__scopeId","data-v-499c136c"]]);function a(t){return String(t??"").replaceAll("&","&amp;").replaceAll("<","&lt;").replaceAll(">","&gt;").replaceAll('"',"&quot;").replaceAll("'","&#39;")}function m(t){return t==null||t===""?"—":typeof t=="number"?Number.isInteger(t)?String(t):t.toLocaleString("zh-CN",{maximumFractionDigits:3}):String(t)}function f(t,e,o){return`<tr>${t.map((r,s)=>{const n=o[s],p=n?.width?` style="width:${a(n.width)}"`:"",l=n?.align?` class="align-${n.align}"`:"";return`<${e}${p}${l}>${r}</${e}>`}).join("")}</tr>`}function N(t){const e=t.paper==="A5"?"A5":"A4",o=e==="A5"?"A5 portrait":"A4 portrait",r=e==="A5"?"8mm":"12mm",s=e==="A5"?' class="paper-a5"':"",n=t.columns,p=f(n.map(i=>a(i.label)),"th",n),l=t.rows.length?t.rows.map(i=>f(n.map(y=>a(m(i[y.key]))),"td",n)).join(""):`<tr><td class="empty" colspan="${n.length}">无明细</td></tr>`,h=t.meta.map(i=>`<div class="meta-item"><span>${a(i.label)}</span><b>${a(m(i.value))}</b></div>`).join(""),g=(t.totals||[]).map(i=>`<div class="total-item"><span>${a(i.label)}</span><b>${a(m(i.value))}</b></div>`).join(""),u=(t.signatures||["制单","仓管","交接人","日期"]).map(i=>`<div class="sign-item"><span>${a(i)}：</span><i></i></div>`).join("");return`<!doctype html>
<html lang="zh-CN">
<head>
<meta charset="utf-8" />
<title>${a(t.title)} ${a(t.code)}</title>
<style>
  @page { size: ${o}; margin: ${r}; }
  * { box-sizing: border-box; }
  body { margin: 0; color: #111827; font-family: "Microsoft YaHei", "PingFang SC", Arial, sans-serif; font-size: 12px; line-height: 1.5; }
  .doc { width: 100%; }
  .head { display: flex; align-items: flex-start; justify-content: space-between; padding-bottom: 14px; border-bottom: 2px solid #111827; }
  .brand { display: flex; align-items: baseline; gap: 8px; }
  .brand-mark { font-size: 20px; font-weight: 700; letter-spacing: 2px; }
  .brand-name { font-size: 12px; color: #4b5563; }
  .title { text-align: right; }
  .title h1 { margin: 0; font-size: 22px; letter-spacing: 4px; }
  .title p { margin: 4px 0 0; font-size: 12px; color: #4b5563; }
  .meta { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 6px 18px; padding: 12px 0; border-bottom: 1px solid #d1d5db; }
  .meta-item { display: flex; gap: 6px; min-width: 0; }
  .meta-item span { flex: 0 0 auto; color: #6b7280; }
  .meta-item b { font-weight: 500; word-break: break-all; }
  table { width: 100%; margin-top: 12px; border-collapse: collapse; table-layout: fixed; }
  th, td { border: 1px solid #9ca3af; padding: 6px 5px; vertical-align: top; word-break: break-word; }
  th { background: #f3f4f6; font-weight: 600; text-align: center; font-size: 11px; }
  thead { display: table-header-group; }
  tr { page-break-inside: avoid; }
  .align-right { text-align: right; }
  .align-center { text-align: center; }
  .align-left { text-align: left; }
  .empty { height: 60px; text-align: center; color: #6b7280; }
  .totals { display: flex; justify-content: flex-end; gap: 22px; padding: 10px 0; border-bottom: 1px solid #d1d5db; }
  .total-item { display: flex; gap: 8px; }
  .total-item span { color: #6b7280; }
  .totals b { font-size: 14px; }
  .remark { margin-top: 10px; min-height: 34px; }
  .remark span { color: #6b7280; }
  .sign { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 18px; margin-top: 34px; }
  .sign-item { display: flex; align-items: flex-end; gap: 6px; }
  .sign-item i { flex: 1; border-bottom: 1px solid #111827; height: 18px; }
  .foot { margin-top: 20px; color: #9ca3af; font-size: 10px; text-align: right; }
  body.paper-a5 { font-size: 10px; }
  body.paper-a5 .head { padding-bottom: 8px; }
  body.paper-a5 .brand-mark { font-size: 16px; }
  body.paper-a5 .brand-name { font-size: 10px; }
  body.paper-a5 .title h1 { font-size: 18px; letter-spacing: 3px; }
  body.paper-a5 .title p { font-size: 10px; }
  body.paper-a5 .meta { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 4px 12px; padding: 8px 0; }
  body.paper-a5 table { margin-top: 8px; }
  body.paper-a5 th, body.paper-a5 td { padding: 3px 3px; }
  body.paper-a5 th, body.paper-a5 td { font-size: 9px; }
  body.paper-a5 th { font-size: 10px; }
  body.paper-a5 .totals { gap: 12px; padding: 7px 0; }
  body.paper-a5 .totals b { font-size: 12px; }
  body.paper-a5 .remark { margin-top: 6px; min-height: 26px; }
  body.paper-a5 .sign { margin-top: 18px; gap: 10px; }
  body.paper-a5 .foot { margin-top: 10px; }
</style>
</head>
<body${s}>
<div class="doc">
  <div class="head">
    <div class="brand"><span class="brand-mark">心飞 WMS</span><span class="brand-name">仓储作业单据</span></div>
    <div class="title"><h1>${a(t.title)}</h1><p>单号：${a(t.code)}</p></div>
  </div>
  <div class="meta">${h}</div>
  <table>
    <thead>${p}</thead>
    <tbody>${l}</tbody>
  </table>
  ${g?`<div class="totals">${g}</div>`:""}
  <p class="remark"><span>备注：</span>${a(t.remark||"—")}</p>
  <div class="sign">${u}</div>
  <div class="foot">打印时间：${a(new Date().toLocaleString("zh-CN",{hour12:!1}))}</div>
</div>
</body>
</html>`}function H(t){const e=window.open("","_blank","width=900,height=1200");if(!e)throw new Error("打印窗口被浏览器拦截，请允许本站弹窗后重试");e.document.open(),e.document.write(N(t)),e.document.close(),e.focus(),e.onafterprint=()=>e.close(),window.setTimeout(()=>e.print(),80)}export{I as D,H as p};
