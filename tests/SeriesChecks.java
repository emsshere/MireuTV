package app.presence;
import java.nio.file.*;
public class SeriesChecks {
    public static void main(String[] args) throws Exception {
        String title="From Me to You: Kimi ni Todoke", subtitle="S1 E1 - Prologue";
        String base="https://static.tvmaze.com/uploads/images/";
        String poster=base+"medium_portrait/1/1.jpg";
        String shows="[{'show':{'id':2,'name':'Kimi ni Todoke','premiered':'2023-01-01'}},{'show':{'id':1,'name':'Kimi ni Todoke','premiered':'2009-01-01','image':{'medium':'"+poster+"'}}}]";
        SeriesArt.Source mock=q->{
            if(q.contains("search/shows")) return q.endsWith("q=Kimi%20ni%20Todoke")?shows:"[]";
            if(q.contains("/shows/2/")) return "{'name':'First-Time Feelings'}";
            return "{'name':'Prologue','image':{'original':'"+base+"original_untouched/1/2.jpg'}}";
        };
        assert SeriesArt.lookup(title,"",subtitle,mock).endsWith("1/2.jpg");
        assert SeriesArt.lookup(title,"","S1 E1",mock).isEmpty();
        assert SeriesArt.lookup("Kimi ni Todoke","2009",subtitle,q->q.contains("search/shows")?shows:"").equals(poster);
        assert SeriesArt.lookup("Kimi ni Todoke","2009",subtitle,q->q.contains("search/shows")?shows:"{'image':{'original':'https://example.com/image.jpg'}}").equals(poster);
        assert SeriesArt.lookup("Other","",subtitle,q->shows).isEmpty();
        if(args.length>0){
            String url=SeriesArt.lookup(title,"",subtitle,q->{
                String file=q.contains("search/shows")?q.substring(q.indexOf('=')+1):
                    "e"+q.split("/shows/")[1].split("/")[0];
                return Files.readString(Paths.get(args[0],file));
            });
            assert url.equals(base+"original_untouched/87/219448.jpg"):url;
            System.out.println(url);
        }
        System.out.println("Series checks passed");
    }
}
