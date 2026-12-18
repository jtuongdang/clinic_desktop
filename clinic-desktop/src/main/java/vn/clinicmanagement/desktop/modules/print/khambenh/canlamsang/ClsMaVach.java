package vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/** Code 39 with start/stop symbols and 10-module quiet zones. Unsupported PIDs are left as text only. */
public final class ClsMaVach {
    /* Character patterns from ZXing Code39Reader, Copyright 2008 ZXing authors.
     * Licensed under the Apache License, Version 2.0 (the "License");
     * you may not use this file except in compliance with the License.
     * You may obtain a copy at http://www.apache.org/licenses/LICENSE-2.0
     * Unless required by applicable law or agreed to in writing, software distributed
     * under the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR
     * CONDITIONS OF ANY KIND, either express or implied. See the License for the
     * specific language governing permissions and limitations under the License.
     * https://github.com/zxing/zxing/blob/master/core/src/main/java/com/google/zxing/oned/Code39Reader.java
     */
    private static final String BANG_CHU_CAI="0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ-. $/+%";
    private static final int[] CAC_MAU={0x034,0x121,0x061,0x160,0x031,0x130,0x070,0x025,0x124,0x064,
            0x109,0x049,0x148,0x019,0x118,0x058,0x00D,0x10C,0x04C,0x01C,0x103,0x043,0x142,0x013,0x112,0x052,0x007,0x106,0x046,0x016,
            0x181,0x0C1,0x1C0,0x091,0x190,0x0D0,0x085,0x184,0x0C4,0x0A8,0x0A2,0x08A,0x02A};
    // Xử lý encode
    public static boolean[] encode(String value){
        if(value==null||value.isBlank())return new boolean[0];
        for(char c:value.toCharArray())if(BANG_CHU_CAI.indexOf(c)<0)return new boolean[0];
        String cacKyHieu="*"+value+"*";boolean[] cacPhanHe=new boolean[20+cacKyHieu.length()*13-1];int at=10;
        for(int i=0;i<cacKyHieu.length();i++){
            char c=cacKyHieu.charAt(i);int mau=c=='*'?0x094:CAC_MAU[BANG_CHU_CAI.indexOf(c)];
            for(int chiSoBit=8;chiSoBit>=0;chiSoBit--){int chieuRong=(mau&(1<<chiSoBit))==0?1:2;for(int j=0;j<chieuRong;j++)cacPhanHe[at++]=(chiSoBit%2==0);}
            if(i<cacKyHieu.length()-1)at++;
        }return cacPhanHe;
    }
    // Vẽ
    public static void draw(Graphics2D g,String value,int x,int y,int width,int height){boolean[] cacPhanHe=encode(value);if(cacPhanHe.length==0)return;double donVi=width/(double)cacPhanHe.length;for(int i=0;i<cacPhanHe.length;i++)if(cacPhanHe[i])g.fill(new Rectangle2D.Double(x+i*donVi,y,donVi,height));}
}
