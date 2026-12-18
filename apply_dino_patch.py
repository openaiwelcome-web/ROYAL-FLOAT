from pathlib import Path

p = Path("app/src/main/assets/index.html")
s = p.read_text(encoding="utf-8")
orig = s

# ========== 1. CSS: پاهای دایناسور دوم ==========
old_css = """.dinosaur.jumping .leg-1,.dinosaur.jumping .leg-2{opacity:0!important;animation:none!important}"""
new_css = """.dinosaur.jumping .leg-1,.dinosaur.jumping .leg-2{opacity:0!important;animation:none!important}
.dinosaur.jumping #d2LegR,.dinosaur.jumping #d2LegL{opacity:0!important;animation:none!important}
#dinosaur2{display:none}
#dinosaur2 img{position:absolute;inset:0;width:100%;height:100%;object-fit:contain;pointer-events:none}
#d2LegR{animation:blinkLeg1 .3s steps(1) infinite}
#d2LegL{animation:blinkLeg2 .3s steps(1) infinite}
#dinoMarketModal .item{width:130px;height:130px;background:#1a1a1a;border:2px solid #555;border-radius:10px;overflow:hidden;cursor:pointer;position:relative}""" 
if old_css not in s:
    raise SystemExit("CSS anchor not found")
s = s.replace(old_css, new_css, 1)

# ========== 2. HTML: دکمه جدید در bottomPanel ==========
old_btn = """<button class="panel-btn" id="homeNavBtn"><img src="https://mr-royalshop.com/file_00000000ca9481f4b8e6c1c3dfdb59f1.png" alt="home"></button>"""
new_btn = """<button class="panel-btn" id="dinoShopBtn"><img src="https://mr-royalshop.com/file_000000004b94821089d2702e2cb8301c.png" alt="dino"></button>
<button class="panel-btn" id="homeNavBtn"><img src="https://mr-royalshop.com/file_00000000ca9481f4b8e6c1c3dfdb59f1.png" alt="home"></button>"""
if old_btn not in s:
    raise SystemExit("homeNavBtn anchor not found")
s = s.replace(old_btn, new_btn, 1)

# ========== 3. HTML: مودال بازار + دایناسور دوم ==========
anchor_dino = """<svg class="dinosaur" id="dinosaur" viewBox="0 0 1536 1536" xmlns="http://www.w3.org/2000/svg">"""
market_html = """<div id="dinosaur2" class="dinosaur">
<img id="d2Body" src="https://images.weserv.nl/?url=mr-royalshop.com/Untitled12_20261218152129.png" alt="">
<img id="d2LegR" src="https://images.weserv.nl/?url=mr-royalshop.com/Untitled12_20261218152102.png" alt="">
<img id="d2LegL" src="https://images.weserv.nl/?url=mr-royalshop.com/Untitled12_20261218152046.png" alt="">
</div>

<div id="dinoMarketModal" style="display:none;position:fixed;inset:0;background:#111;z-index:9999;flex-direction:column">
<div style="padding:12px;display:flex;justify-content:space-between;align-items:center;background:#222;color:#fff">
<span style="font-family:'Press Start 2P',monospace;font-size:12px">CHOOSE DINO</span>
<button id="closeDinoMarket" style="background:#e11;color:#fff;border:none;padding:8px 14px;border-radius:6px;font-family:'Press Start 2P',monospace;font-size:10px;cursor:pointer">CLOSE</button>
</div>
<div id="market" style="flex:1;display:flex;gap:10px;padding:14px;justify-content:center;align-items:flex-start;flex-wrap:wrap">
<div class="item" data-dino="dino1" data-url="https://mr-royalshop.com/Picsart_26-12-17_18-23-01-529.png"></div>
<div class="item" data-dino="dino2" data-url="https://mr-royalshop.com/7.png"></div>
</div>
</div>

""" + anchor_dino
if anchor_dino not in s:
    raise SystemExit("dinosaur svg anchor not found")
s = s.replace(anchor_dino, market_html, 1)

# ========== 4. JS: منطق بازار + انتخاب دایناسور ==========
js_anchor = """document.getElementById("homeNavBtn").click();"""
js_add = """document.getElementById("homeNavBtn").click();

/* ===== DINO MARKET (2D preview) ===== */
(function(){
  const modal = document.getElementById("dinoMarketModal");
  const openBtn = document.getElementById("dinoShopBtn");
  const closeBtn = document.getElementById("closeDinoMarket");
  if(!modal || !openBtn) return;

  openBtn.addEventListener("click", ()=>{
    // refresh active state
    const sel = localStorage.getItem("selectedDino") || "dino1";
    modal.querySelectorAll(".item").forEach(it=>{
      it.classList.toggle("active", it.dataset.dino === sel);
      it.style.borderColor = it.dataset.dino === sel ? "#7ed957" : "#555";
    });
    modal.style.display = "flex";
  });
  closeBtn.addEventListener("click", ()=> modal.style.display = "none");
  modal.addEventListener("click", (e)=>{ if(e.target === modal) modal.style.display = "none"; });

  modal.querySelectorAll(".item").forEach(item=>{
    // 2D preview via img
    const url = item.dataset.url;
    const img = document.createElement("img");
    img.src = "https://images.weserv.nl/?url=" + encodeURIComponent(url.replace(/^https?:\\/\\//,""));
    img.style.cssText = "width:100%;height:100%;object-fit:contain;display:block;pointer-events:none";
    img.onerror = ()=>{ item.style.background = "#333"; };
    item.appendChild(img);

    item.addEventListener("click", ()=>{
      const sel = item.dataset.dino;
      localStorage.setItem("selectedDino", sel);
      applySelectedDino();
      modal.style.display = "none";
    });
  });

  function applySelectedDino(){
    const sel = localStorage.getItem("selectedDino") || "dino1";
    const d1 = document.getElementById("dinosaur");
    const d2 = document.getElementById("dinosaur2");
    if(!d1 || !d2) return;
    if(sel === "dino2"){
      d1.style.display = "none";
      d2.style.display = "block";
    } else {
      d1.style.display = "block";
      d2.style.display = "none";
    }
  }
  window.applySelectedDino = applySelectedDino;
  applySelectedDino();
})();"""
if js_anchor not in s:
    raise SystemExit("JS anchor not found")
s = s.replace(js_anchor, js_add, 1)

# ========== 5. JS: اعمال انتخاب در startGame ==========
old_start = """function startGame(){
  homeScreen.style.display="none";"""
new_start = """function startGame(){
  if(window.applySelectedDino) window.applySelectedDino();
  homeScreen.style.display="none";"""
if old_start not in s:
    raise SystemExit("startGame anchor not found")
s = s.replace(old_start, new_start, 1)

# ========== 6. JS: پرش — کلاس jumping روی هر دو دایناسور ==========
old_jump = """jumpVelocity=jumpPower; dinosaur.classList.add("jumping");"""
new_jump = """jumpVelocity=jumpPower; dinosaur.classList.add("jumping"); var _d2=document.getElementById("dinosaur2"); if(_d2)_d2.classList.add("jumping");"""
if old_jump not in s:
    raise SystemExit("jump anchor not found")
s = s.replace(old_jump, new_jump, 1)

old_land = """if(jumpHeight<=0){ jumpHeight=0; jumpVelocity=0; dinosaur.classList.remove("jumping"); }"""
new_land = """if(jumpHeight<=0){ jumpHeight=0; jumpVelocity=0; dinosaur.classList.remove("jumping"); var _d2=document.getElementById("dinosaur2"); if(_d2)_d2.classList.remove("jumping"); }"""
if old_land not in s:
    raise SystemExit("land anchor not found")
s = s.replace(old_land, new_land, 1)

# ========== 7. JS: انتقال translateY به هر دو دایناسور ==========
old_move = """dinosaur.style.transform=`translateY(calc(-50% - ${jumpHeight}px))`;"""
new_move = """var _tf=`translateY(calc(-50% - ${jumpHeight}px))`; dinosaur.style.transform=_tf; var _d2m=document.getElementById("dinosaur2"); if(_d2m)_d2m.style.transform=_tf;"""
if old_move not in s:
    raise SystemExit("move anchor not found")
s = s.replace(old_move, new_move, 1)

# ========== 8. reset در startGame ==========
old_reset = """dinosaur.classList.remove("jumping"); dinosaur.style.transform="translateY(-50%)";"""
new_reset = """dinosaur.classList.remove("jumping"); dinosaur.style.transform="translateY(-50%)"; var _d2r=document.getElementById("dinosaur2"); if(_d2r){_d2r.classList.remove("jumping"); _d2r.style.transform="translateY(-50%)";}"""
if old_reset not in s:
    raise SystemExit("reset anchor not found")
s = s.replace(old_reset, new_reset, 1)

if s == orig:
    raise SystemExit("Nothing changed!")

p.write_text(s, encoding="utf-8")
print("OK - patch applied")
