-- Vivido Full Database Schema
-- Run this in the Supabase SQL Editor

-- Enable UUID extension
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- 1. Profiles Table
CREATE TABLE IF NOT EXISTS public.profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    username TEXT UNIQUE,
    display_name TEXT,
    bio TEXT,
    avatar_url TEXT,
    email TEXT,
    visibility TEXT DEFAULT 'PUBLIC',
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 2. Workspaces Table
CREATE TABLE IF NOT EXISTS public.workspaces (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name TEXT NOT NULL,
    owner_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    is_personal BOOLEAN DEFAULT true,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 3. Rooms Table
CREATE TABLE IF NOT EXISTS public.rooms (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name TEXT NOT NULL,
    description TEXT,
    owner_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    is_public BOOLEAN DEFAULT true,
    is_password_protected BOOLEAN DEFAULT false,
    password TEXT,
    type TEXT DEFAULT 'DEFAULT',
    tags TEXT[] DEFAULT '{}',
    member_limit INTEGER DEFAULT 100,
    is_archived BOOLEAN DEFAULT false,
    is_read_only BOOLEAN DEFAULT false,
    workspace_id UUID REFERENCES public.workspaces(id) ON DELETE SET NULL,
    cover_image TEXT,
    template TEXT DEFAULT 'NONE',
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 4. Room Members (Participants) Table
CREATE TABLE IF NOT EXISTS public.room_members (
    room_id UUID NOT NULL REFERENCES public.rooms(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    role TEXT NOT NULL DEFAULT 'editor', -- 'owner', 'editor', 'viewer'
    joined_at TIMESTAMPTZ DEFAULT NOW(),
    PRIMARY KEY (room_id, user_id)
);

-- 5. Canvas Elements Table
CREATE TABLE IF NOT EXISTS public.canvas_elements (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    room_id UUID NOT NULL REFERENCES public.rooms(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES auth.users(id),
    type TEXT NOT NULL,
    color INTEGER NOT NULL,
    stroke_width FLOAT NOT NULL,
    z_index INTEGER NOT NULL,
    opacity FLOAT DEFAULT 1,
    is_locked BOOLEAN DEFAULT false,
    is_hidden BOOLEAN DEFAULT false,
    points JSONB, -- For drawing paths
    path_type TEXT,
    x FLOAT,
    y FLOAT,
    width FLOAT,
    height FLOAT,
    corner_radius FLOAT,
    fill_color INTEGER,
    border_style TEXT,
    center_x FLOAT,
    center_y FLOAT,
    radius FLOAT,
    text TEXT,
    font_size FLOAT,
    font_family TEXT,
    is_bold BOOLEAN,
    is_italic BOOLEAN,
    alignment TEXT,
    start_x FLOAT,
    start_y FLOAT,
    end_x FLOAT,
    end_y FLOAT,
    arrow_type TEXT,
    url TEXT,
    rotation FLOAT,
    background_color INTEGER,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 6. Chat Messages Table
CREATE TABLE IF NOT EXISTS public.chat_messages (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    room_id UUID NOT NULL REFERENCES public.rooms(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    user_name TEXT NOT NULL,
    content TEXT NOT NULL,
    timestamp BIGINT NOT NULL,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 7. Canvas Comments Table
CREATE TABLE IF NOT EXISTS public.canvas_comments (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    room_id UUID NOT NULL REFERENCES public.rooms(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    user_name TEXT NOT NULL,
    element_id TEXT NOT NULL,
    content TEXT NOT NULL,
    x REAL NOT NULL,
    y REAL NOT NULL,
    timestamp BIGINT NOT NULL,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- RLS POLICIES --

ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.workspaces ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.rooms ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.room_members ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.canvas_elements ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.chat_messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.canvas_comments ENABLE ROW LEVEL SECURITY;

-- Profiles
CREATE POLICY "Public profiles are viewable by everyone" ON public.profiles FOR SELECT USING (true);
CREATE POLICY "Users can insert their own profile" ON public.profiles FOR INSERT WITH CHECK (auth.uid() = id);
CREATE POLICY "Users can update their own profile" ON public.profiles FOR UPDATE USING (auth.uid() = id);

-- Workspaces
CREATE POLICY "Users can view their workspaces" ON public.workspaces FOR SELECT USING (owner_id = auth.uid());
CREATE POLICY "Users can create workspaces" ON public.workspaces FOR INSERT WITH CHECK (auth.uid() = owner_id);
CREATE POLICY "Owners can update their workspaces" ON public.workspaces FOR UPDATE USING (owner_id = auth.uid());

-- Rooms
CREATE POLICY "Rooms viewable by members or public" ON public.rooms
    FOR SELECT USING (is_public OR owner_id = auth.uid() OR EXISTS (
        SELECT 1 FROM public.room_members WHERE room_id = public.rooms.id AND user_id = auth.uid()
    ));
CREATE POLICY "Users can create rooms" ON public.rooms FOR INSERT WITH CHECK (auth.uid() = owner_id);
CREATE POLICY "Owners can update rooms" ON public.rooms FOR UPDATE USING (auth.uid() = owner_id);

-- Room Members
CREATE POLICY "Members viewable by room members" ON public.room_members
    FOR SELECT USING (EXISTS (
        SELECT 1 FROM public.room_members rm WHERE rm.room_id = room_members.room_id AND rm.user_id = auth.uid()
    ));
CREATE POLICY "Owners can add members" ON public.room_members
    FOR INSERT WITH CHECK (EXISTS (
        SELECT 1 FROM public.rooms WHERE id = room_id AND owner_id = auth.uid()
    ));

-- Canvas Elements
CREATE POLICY "Elements viewable by room members" ON public.canvas_elements
    FOR SELECT USING (EXISTS (
        SELECT 1 FROM public.room_members WHERE room_id = canvas_elements.room_id AND user_id = auth.uid()
    ));
CREATE POLICY "Members can insert elements" ON public.canvas_elements
    FOR INSERT WITH CHECK (EXISTS (
        SELECT 1 FROM public.room_members WHERE room_id = canvas_elements.room_id AND user_id = auth.uid()
    ));
CREATE POLICY "Members can update elements" ON public.canvas_elements
    FOR UPDATE USING (EXISTS (
        SELECT 1 FROM public.room_members WHERE room_id = canvas_elements.room_id AND user_id = auth.uid()
    ));

-- REALTIME CONFIG --

ALTER PUBLICATION supabase_realtime ADD TABLE public.rooms;
ALTER PUBLICATION supabase_realtime ADD TABLE public.canvas_elements;
ALTER PUBLICATION supabase_realtime ADD TABLE public.chat_messages;
ALTER PUBLICATION supabase_realtime ADD TABLE public.canvas_comments;
ALTER PUBLICATION supabase_realtime ADD TABLE public.room_members;

-- STORAGE SETUP --

INSERT INTO storage.buckets (id, name, public) VALUES ('avatars', 'avatars', true) ON CONFLICT (id) DO NOTHING;
INSERT INTO storage.buckets (id, name, public) VALUES ('canvas_images', 'canvas_images', true) ON CONFLICT (id) DO NOTHING;

CREATE POLICY "Avatar images are public" ON storage.objects FOR SELECT USING (bucket_id = 'avatars');
CREATE POLICY "Users can upload their own avatar" ON storage.objects
    FOR INSERT WITH CHECK (bucket_id = 'avatars' AND auth.uid()::text = (storage.foldername(name))[1]);

CREATE POLICY "Canvas images are public" ON storage.objects FOR SELECT USING (bucket_id = 'canvas_images');
CREATE POLICY "Members can upload canvas images" ON storage.objects
    FOR INSERT WITH CHECK (
        bucket_id = 'canvas_images' AND
        EXISTS (
            SELECT 1 FROM public.room_members
            WHERE room_id::text = (storage.foldername(name))[1]
            AND user_id = auth.uid()
        )
    );

-- AUTH TRIGGER --

CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS TRIGGER AS $$
BEGIN
    INSERT INTO public.profiles (id, username, display_name, avatar_url, email)
    VALUES (
        new.id,
        COALESCE(new.raw_user_meta_data->>'username', split_part(new.email, '@', 1)),
        new.raw_user_meta_data->>'display_name',
        new.raw_user_meta_data->>'avatar_url',
        new.email
    );
    RETURN new;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- Create the trigger
DROP TRIGGER IF EXISTS on_auth_user_created ON auth.users;
CREATE TRIGGER on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW EXECUTE FUNCTION public.handle_new_user();
