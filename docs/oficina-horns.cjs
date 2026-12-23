// node docs/oficina-horns.cjs
const http = require('node:http')
const fs = require('node:fs')
const port = 18746
http.createServer((req,res)=>{
  const page=req.url==='/'?'/oficina-horns.html':req.url
  const model=/^\/concepts\/[a-z_]+\/v\d+\.bbmodel$/.test(page)
  if(req.headers.host !== '127.0.0.1:'+port || req.method !== 'GET' ||
     !(model || ['/oficina-horns.html','/concepts/viewer.html'].includes(page))){
    res.writeHead(404).end()
    return
  }
  fs.readFile(__dirname+page,(error,data)=>{
    if(error) return res.writeHead(404).end()
    res.writeHead(200,{'Content-Type':model?'application/json':'text/html; charset=utf-8','Cache-Control':'no-store'})
    res.end(data)
  })
}).listen(port,'127.0.0.1',()=>console.log('http://127.0.0.1:'+port+'/'))
