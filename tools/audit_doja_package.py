#!/usr/bin/env python3
"""Read-only inventory of a DoJa JAM/JAR/SP package; Python stdlib only."""
from __future__ import annotations
import argparse, hashlib, json, re, struct, zipfile
from pathlib import Path

def sha256(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()

def parse_class(data: bytes) -> dict:
    if data[:4] != bytes.fromhex("cafebabe"):
        raise ValueError("invalid class magic")
    minor, major = struct.unpack_from(">HH", data, 4)
    count = struct.unpack_from(">H", data, 8)[0]
    cp = [None] * count
    pos = 10
    i = 1
    while i < count:
        tag = data[pos]; pos += 1
        if tag == 1:
            n = struct.unpack_from(">H", data, pos)[0]; pos += 2
            raw = data[pos:pos+n]; pos += n
            cp[i] = (tag, raw.decode("utf-8", "replace"))
        elif tag in (3, 4):
            cp[i] = (tag, data[pos:pos+4]); pos += 4
        elif tag in (5, 6):
            cp[i] = (tag, data[pos:pos+8]); pos += 8
            i += 1
        elif tag in (7, 8, 16, 19, 20):
            cp[i] = (tag, struct.unpack_from(">H", data, pos)[0]); pos += 2
        elif tag in (9, 10, 11, 12, 17, 18):
            cp[i] = (tag, struct.unpack_from(">HH", data, pos)); pos += 4
        elif tag == 15:
            cp[i] = (tag, (data[pos], struct.unpack_from(">H", data, pos+1)[0])); pos += 3
        else:
            raise ValueError(f"unknown constant-pool tag {tag} at #{i}")
        i += 1

    def utf(idx):
        item = cp[idx] if 0 < idx < len(cp) else None
        return item[1] if item and item[0] == 1 else f"<cp:{idx}>"
    def class_name(idx):
        item = cp[idx] if 0 < idx < len(cp) else None
        return utf(item[1]) if item and item[0] == 7 else f"<class:{idx}>"
    refs = []
    class_refs = set()
    strings = set()
    for idx, item in enumerate(cp):
        if not item: continue
        tag, val = item
        if tag == 7:
            class_refs.add(class_name(idx))
        elif tag == 8:
            strings.add(utf(val))
        elif tag in (9, 10, 11):
            owner_idx, nt_idx = val
            nt = cp[nt_idx] if nt_idx < len(cp) else None
            if nt and nt[0] == 12:
                name_idx, desc_idx = nt[1]
                refs.append({
                    "kind": {9:"field",10:"method",11:"interface-method"}[tag],
                    "owner": class_name(owner_idx),
                    "name": utf(name_idx),
                    "descriptor": utf(desc_idx)
                })
    return {
        "class_version": f"{major}.{minor}",
        "class_refs": sorted(class_refs),
        "member_refs": sorted(refs, key=lambda x:(x["owner"],x["name"],x["descriptor"])),
        "string_constants": sorted(strings)
    }

def parse_jam(path: Path) -> dict:
    raw = path.read_bytes()
    text = raw.decode("utf-8-sig", "replace")
    fields = {}
    for line in text.splitlines():
        if "=" in line:
            k,v=line.split("=",1); fields[k.strip()]=v.strip()
    return {"sha256":sha256(raw),"size":len(raw),"fields":fields}

def main():
    ap=argparse.ArgumentParser()
    ap.add_argument("--jam",type=Path,default=Path("mhi_9_ID.jam"))
    ap.add_argument("--jar",type=Path,default=Path("mhi_9_ID.jar"))
    ap.add_argument("--sp",type=Path,default=Path("mhi_9_ID.sp"))
    ap.add_argument("--out",type=Path,default=Path("doja-game-audit"))
    a=ap.parse_args(); a.out.mkdir(parents=True,exist_ok=True)
    report={"jam":parse_jam(a.jam),"jar":{"sha256":sha256(a.jar.read_bytes()),"size":a.jar.stat().st_size,"entries":[]},"sp":{}}
    api_refs=set(); all_refs=[]
    with zipfile.ZipFile(a.jar) as z:
        for info in z.infolist():
            item={"name":info.filename,"size":info.file_size,"compressed_size":info.compress_size,"crc32":f"{info.CRC:08x}"}
            if info.filename.endswith(".class"):
                parsed=parse_class(z.read(info))
                item.update(parsed)
                for name in parsed["class_refs"]:
                    if name.startswith(("com/","javax/","java/","jp/")):
                        api_refs.add(name)
                all_refs.extend(parsed["member_refs"])
            report["jar"]["entries"].append(item)
    report["jar"]["class_count"]=sum(1 for e in report["jar"]["entries"] if e["name"].endswith(".class"))
    report["jar"]["referenced_api_classes"]=sorted(api_refs)
    report["jar"]["member_reference_count"]=len(all_refs)
    if a.sp.exists():
        b=a.sp.read_bytes()
        printable=re.findall(rb"[\x20-\x7e]{5,}",b)
        report["sp"]={"sha256":sha256(b),"size":len(b),"first_32_bytes_hex":b[:32].hex(),"nonzero_bytes":sum(x!=0 for x in b),"printable_strings":[x.decode("ascii","replace") for x in printable[:200]]}
    (a.out/"doja-game-audit.json").write_text(json.dumps(report,indent=2,ensure_ascii=False)+"\n",encoding="utf-8")
    lines=["# Monster Hunter DoJa package audit","",f"- JAM SHA-256: {report['jam']['sha256']}",f"- JAR SHA-256: {report['jar']['sha256']}",f"- SP SHA-256: {report['sp'].get('sha256','missing')}","", "## JAM fields",""]
    lines += [f"- **{k}:** {v}" for k,v in report["jam"]["fields"].items()]
    lines += ["","## JAR classes and API references","",f"- Class files: {report['jar']['class_count']}",f"- Member references: {len(all_refs)}",""]
    for e in report["jar"]["entries"]:
        if e["name"].endswith(".class"):
            lines += [f"### {e['name']} (class version {e['class_version']})","", "**Class references**", ""]
            lines += [f"- {x}" for x in e["class_refs"]]
            lines += ["","**Member references**",""]
            lines += [f"- {x['owner']}.{x['name']}{x['descriptor']} ({x['kind']})" for x in e["member_refs"]]
            lines += [""]
    lines += ["## SP preliminary fingerprint","",f"- Size: {report['sp'].get('size')}",f"- Non-zero bytes: {report['sp'].get('nonzero_bytes')}",f"- First 32 bytes: {report['sp'].get('first_32_bytes_hex')}","", "Strings below are clues only; they do not establish the SP format.",""]
    lines += [f"- {s}" for s in report["sp"].get("printable_strings",[])]
    (a.out/"doja-game-audit.md").write_text("\n".join(lines)+"\n",encoding="utf-8")
    print(f"Audited {report['jar']['class_count']} classes; output: {a.out}")

if __name__=="__main__": main()
