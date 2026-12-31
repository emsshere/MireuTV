package app.presence;
class PosterChecks {
    public static void main(String[] args)throws Exception{
        Posters.Movie film=Posters.movie("tt0087363",url->{
            assert url.endsWith("/meta/movie/tt0087363.json");
            return "{'meta':{'id':'tt0087363','releaseInfo':'1984','genres':['Comedy',null,'Comedy','Horror','Fantasy','Family']}}";
        });
        assert NowPlaying.movieTitle("Gremlins",film.year).equals("Gremlins (1984)");
        assert NowPlaying.movieTitle("Gremlins (1984)",film.year).equals("Gremlins (1984)");
        assert NowPlaying.movieDetail(false,film.genres,3624000).equals("Comedy · Horror · Fantasy");
        assert NowPlaying.movieDetail(true,film.genres,3624000).equals("⏸ Paused at 1:00:24");
        assert NowPlaying.movieDetail(true,"",34000).equals("⏸ Paused at 0:34");
        assert NowPlaying.movieDetail(false,"",0).equals("🎬 Watching a movie");
        try{
            Posters.movie("tt0087363",url->"{'meta':{'id':'tt1234567'}}");
            throw new AssertionError("Mismatched movie");
        }catch(java.io.IOException expected){}
        assert Recovery.delay(0)==3000;
        assert Recovery.delay(3)==24000;
        assert Recovery.delay(1000)==300000;
        PlaybackMemory memory=new PlaybackMemory();
        memory.update("Midnight Diner","S01E02","tt1234567",1477000,551000,false,1000);
        memory.update("Midnight Diner","S01E02","tt1234567",1477000,551000,true,2000);
        String[] result=memory.update("Midnight Diner","Midnight Diner","",1477000,551000,false,2500);
        assert result[0].equals("S01E02") && result[1].equals("tt1234567");
        assert memory.update("Other","","",1477000,551000,true,2700)[1].isEmpty();
        Policy.mode=Policy.owner=Policy.STREMIO;
        assert Policy.allowed("com.stremio.one") && !Policy.allowed("com.nuvio.tv");
        assert !Policy.allowed("com.stremio.one.fake");
        assert Policy.cardDetail(false,"Midnight Diner","Midnight  Diner").equals("Playing on Stremio");
        assert Policy.cardDetail(true,"Midnight Diner","Midnight Diner").equals("Paused");
        assert Policy.cardDetail(false,"Midnight Diner","").equals("Playing on Stremio");
        assert Policy.movie("Angel’s Egg","Angel's Egg");
        assert StremioEpisode.parse("Show - S2E4 - Return","","")[1].equals("S02E04 - Return");
        assert StremioEpisode.parse("Show","Return","tt1234567:2:4")[1].equals("S02E04 - Return");
        assert Posters.id("tt1234567:2:4").equals("tt1234567");
        assert Posters.id("https://private/tt1234567").isEmpty();
        assert NowPlaying.detail(true,"Series","S01E05 - Return",34000).equals("⏸ Paused at 0:34  ·  Season 1 · Episode 5 · Return");
        assert NowPlaying.detail(true,"Film","Film",3661000).equals("⏸ Paused at 1:01:01");
        assert NowPlaying.link("Film","","tt1234567").equals("https://www.imdb.com/title/tt1234567/");
        assert NowPlaying.link("A & B","2001","bad").endsWith("A%20%26%20B%20%282001%29");
        assert NowPlaying.link("","","").isEmpty();
        String[] release={"",""};
        SeriesArt.Source two=q->"{'metas':[{'name':'Film','year':1987,'id':'tt1234567'},{'name':'Film','year':2001,'id':'tt7654321'}]}";
        assert Posters.find("Film","","Film",release,two).isEmpty();
        assert Posters.find("Film","2001","Film",release,two).contains("tt7654321");
        assert release[1].equals("tt7654321");
        assert Posters.find("Film","1987","Film",release,q->{
            if(q.contains("cinemeta"))throw new java.io.IOException();
            return "{'d':[{'l':'Film','qid':'movie','y':1987,'id':'tt1234567'}]}";
        }).contains("tt1234567");
    }
}
