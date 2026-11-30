package com.xiaohe66.mc.meteor.lotus;
import java.util.Comparator;
import java.util.List;
public enum PrinterSorter {
   a { @Override public void a(List<PrinterBlockState> blocks) { blocks.sort((x,y) -> Double.compare(y.b(), x.b())); } },
   b { @Override public void a(List<PrinterBlockState> blocks) { blocks.sort(Comparator.comparingDouble(BlockPosWarp::b)); } };
   public abstract void a(List<PrinterBlockState> blocks);
}
