-- Enable UUID extension
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- Profiles Table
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

-- Workspaces Table
CREATE TABLE IF NOT EXISTS public.workspaces (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name TEXT NOT NULL,
    owner_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    is_personal BOOLEAN DEFAULT true,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- Rooms Table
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

-- Room Members Table
CREATE TABLE IF NOT EXISTS public.room_members (
    room_id UUID NOT NULL REFERENCES public.rooms(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    role TEXT NOT NULL DEFAULT 'editor', -- 'owner', 'editor', 'viewer'
    joined_at TIMESTAMPTZ DEFAULT NOW(),
    PRIMARY KEY (room_id, user_id)
);

-- Canvas Elements Table
CREATE TABLE IF NOT EXISTS public.canvas_elements (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    room_id UUID NOT NULL REFERENCES public.rooms(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES auth.users(id),
    type TEXT NOT NULL, -- For Kotlin sealed class discriminator
    color INTEGER NOT NULL,
    stroke_width FLOAT NOT NULL,
    z_index INTEGER NOT NULL,
    opacity FLOAT DEFAULT 1,
    is_locked BOOLEAN DEFAULT false,
    is_hidden BOOLEAN DEFAULT false,
    points JSONB, -- For drawing paths
    path_type TEXT, -- FREEHAND, HIGHLIGHTER, etc.
    x FLOAT,
    y FLOAT,
    width FLOAT,
    height FLOAT,
    corner_radius FLOAT,
    fill_color INTEGER,
    border_style TEXT, -- SOLID, DASHED, etc.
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
    arrow_type TEXT, -- SINGLE, DOUBLE, etc.
    url TEXT, -- For images
    rotation FLOAT, -- For images
    background_color INTEGER, -- For sticky notes
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- Chat Messages Table
CREATE TABLE IF NOT EXISTS public.chat_messages (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    room_id UUID NOT NULL REFERENCES public.rooms(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    user_name TEXT NOT NULL,
    content TEXT NOT NULL,
    timestamp BIGINT NOT NULL,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- Canvas Comments Table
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

-- Enable RLS for all tables
ALTER TABLE public.workspaces ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.rooms ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.room_members ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.canvas_elements ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.chat_messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.canvas_comments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;

-- Policies for Profiles
CREATE POLICY "Public profiles are viewable by everyone" ON public.profiles
    FOR SELECT USING (true);

CREATE POLICY "Users can insert their own profile" ON public.profiles
    FOR INSERT WITH CHECK (auth.uid() = id);

CREATE POLICY "Users can update their own profile" ON public.profiles
    FOR UPDATE USING (auth.uid() = id);

-- Policies for Rooms
CREATE POLICY "Public rooms are viewable by everyone" ON public.rooms
    FOR SELECT USING (is_public OR owner_id = auth.uid());

CREATE POLICY "Users can create rooms" ON public.rooms
    FOR INSERT WITH CHECK (auth.uid() = owner_id);

CREATE POLICY "Owners can update their rooms" ON public.rooms
    FOR UPDATE USING (auth.uid() = owner_id);

-- Policies for Room Members
CREATE POLICY "Members can view other members" ON public.room_members
    FOR SELECT USING (EXISTS (
        SELECT 1 FROM public.room_members WHERE room_id = public.room_members.room_id AND user_id = auth.uid()
    ));

-- Policies for Canvas Elements
CREATE POLICY "Members can view elements" ON public.canvas_elements
    FOR SELECT USING (EXISTS (
        SELECT 1 FROM public.room_members WHERE room_id = canvas_elements.room_id AND user_id = auth.uid()
    ));

CREATE POLICY "Members can insert elements" ON public.canvas_elements
    FOR INSERT WITH CHECK (EXISTS (
        SELECT 1 FROM public.room_members WHERE room_id = canvas_elements.room_id AND user_id = auth.uid()
    ));

-- Enable Realtime for relevant tables
ALTER PUBLICATION supabase_realtime ADD TABLE public.rooms;
ALTER PUBLICATION supabase_realtime ADD TABLE public.canvas_elements;
ALTER PUBLICATION supabase_realtime ADD TABLE public.chat_messages;
ALTER PUBLICATION supabase_realtime ADD TABLE public.canvas_comments;
ALTER PUBLICATION supabase_realtime ADD TABLE public.room_members;
