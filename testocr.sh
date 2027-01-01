set -eu
convert -background white -fill black -font DejaVu-Sans -pointsize 54 -bordercolor white -border 28 label:'Kural Agent 51' out/ocr.png
tesseract out/ocr.png stdout --tessdata-dir deps --oem 1 -l eng+tam --psm 7 |grep -F 'Kural Agent 51'
python - <<'PY'
from PIL import Image, ImageFont, ImageDraw
page=Image.new('L',(590,112),255)
ImageDraw.Draw(page).text((20,12),'தமிழ் மொழி',font=ImageFont.truetype('/usr/share/fonts/truetype/noto/NotoSansTamil-Regular.ttf',60),fill=0)
page.save('out/ta.png')
PY
tesseract out/ta.png stdout --tessdata-dir deps --oem 1 -l eng+tam --psm 7 | python -c "import sys; s=sys.stdin.read().replace(chr(8204), '').strip();print(s);assert s=='தமிழ் மொழி'"
