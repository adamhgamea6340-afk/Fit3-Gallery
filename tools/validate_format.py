# Quick format sanity check (pure Python)
import struct
w,h=256,402
hdr=b'F3I1'+struct.pack('<HH',w,h)
assert len(hdr)==8 and hdr[4:]==b'\x00\x01\x92\x01'
print('F3I1 header OK; expected file bytes:',8+w*h*2)
