import edu.sustech.xiangqi.model.*;
import edu.sustech.xiangqi.ai.*;
import java.util.*;
public class BrowserParity {
 public static void main(String[] args) {
  Random rng=new Random(20261211);Board b=new Board();Evaluator hand=new Evaluator();NeuralEvaluator neural=new NeuralEvaluator();
  for(int sample=0;sample<240;sample++){
   if(sample%40==0||b.isGameOver())b=new Board();
   StringBuilder s=new StringBuilder("{\"cells\":[");
   for(int i=0;i<90;i++){if(i>0)s.append(',');Piece p=b.getPieceAt(i/9,i%9);int v=p instanceof GeneralPiece?1:p instanceof AdvisorPiece?2:p instanceof ElephantPiece?3:p instanceof HorsePiece?4:p instanceof RookPiece?5:p instanceof CannonPiece?6:p instanceof SoldierPiece?7:0;s.append(p==null?0:p.isRed()?v:-v);}
   s.append("],\"turn\":").append(b.isRedTurn()?1:-1).append(",\"redCheck\":").append(b.isInCheck(true)).append(",\"blackCheck\":").append(b.isInCheck(false)).append(",\"evaluation\":").append(hand.evaluate(b)).append(",\"neural\":").append(neural.evaluate(b)).append(",\"legal\":[");
   ArrayList<Move> moves=b.getLegalMoves();
   for(int i=0;i<moves.size();i++){if(i>0)s.append(',');Move m=moves.get(i);s.append((m.fromRow()*9+m.fromCol())*90+m.toRow()*9+m.toCol());}
   System.out.println(s.append("]}"));
   if(!moves.isEmpty()){Move m=moves.get(rng.nextInt(moves.size()));b.tryMove(m.fromRow(),m.fromCol(),m.toRow(),m.toCol());}
  }
 }
}
